import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

val began = System.nanoTime()
fun secs() = (System.nanoTime() - began) / 1e9
fun event(msg: String) = println("%5.1f s  %s".format(secs(), msg))

val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build()
fun call(method: String, uri: URI): Pair<Int, String> = try {
    val req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).method(method, HttpRequest.BodyPublishers.noBody()).build()
    http.send(req, HttpResponse.BodyHandlers.ofString()).let { it.statusCode() to it.body() }
} catch (e: IOException) {
    -1 to e.toString()
}

/** One running server process. */
class Instance(val name: String, val release: String, val process: Process, val uri: URI) {
    @Volatile var inRotation = false
}

/** A round-robin load balancer that only uses instances whose /ready says 200 (L42 + Part 3). */
class Balancer : AutoCloseable {
    val instances = CopyOnWriteArrayList<Instance>()
    private val next = AtomicInteger()
    private val running = AtomicBoolean(true)
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 200)
    val uri: URI get() = URI("http://127.0.0.1:${server.address.port}")

    init {
        server.executor = Executors.newVirtualThreadPerTaskExecutor()
        server.createContext("/") { ex ->
            val up = instances.filter { it.inRotation }
            val (status, body) = if (up.isEmpty()) 503 to "no instance ready"
                else call(ex.requestMethod, up[Math.floorMod(next.getAndIncrement(), up.size)].uri.resolve(ex.requestURI))
            val bytes = body.toByteArray()
            ex.sendResponseHeaders(if (status < 0) 502 else status, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        Thread.ofPlatform().daemon().start {
            while (running.get()) {
                instances.forEach { it.inRotation = call("GET", it.uri.resolve("/ready")).first == 200 }
                Thread.sleep(200)
            }
        }
    }

    override fun close() { running.set(false); server.stop(0) }
}

/** Four clients that sign members up and read members back, nonstop, through the balancer. */
class Load(private val base: URI) {
    val requests = AtomicInteger(); val failed = AtomicInteger(); val wrong = AtomicInteger()
    private val expected = ConcurrentHashMap<Long, String>()
    private val running = AtomicBoolean(true)
    private val counter = AtomicInteger()
    private val clients = (1..4).map { Thread.ofVirtual().start { loop() } }
    val firstErrors = CopyOnWriteArrayList<String>()

    private fun loop() {
        while (running.get()) {
            val n = counter.incrementAndGet()
            val name = "Member $n"
            val (s1, id) = call("POST", base.resolve("/members?name=Member%20$n&email=m$n@example.com"))
            count(s1 == 201, s1, id)
            if (s1 == 201) expected[id.toLong()] = name
            val ids = expected.keys.toList()
            if (ids.isEmpty()) continue
            val pick = ids[ThreadLocalRandom.current().nextInt(ids.size)]
            val (s2, got) = call("GET", base.resolve("/members/$pick"))
            count(s2 == 200, s2, got)
            if (s2 == 200 && got != expected[pick]) wrong.incrementAndGet()
        }
    }

    private fun count(ok: Boolean, status: Int, body: String) {
        requests.incrementAndGet()
        if (!ok) { failed.incrementAndGet(); if (firstErrors.size < 2) firstErrors += "$status ${body.take(90)}" }
    }

    fun stop() { running.set(false); clients.forEach { it.join() } }
}

/**
 * Watches the load's error rate like an SLO alert (99.9%, page at burn rate 14.4), but with the
 * windows shrunk to fit a 15-second incident: 3 s long and 0.25 s short (1/12, as the workbook suggests).
 */
class Monitor(private val load: Load) {
    private val samples = CopyOnWriteArrayList<Triple<Double, Int, Int>>()   // time, requests, failed
    @Volatile var firing = false
    @Volatile var firedAt = -1.0
    private val running = AtomicBoolean(true)
    private val thread = Thread.ofPlatform().daemon().start {
        var lastStatus = secs()
        while (running.get()) {
            val now = secs()
            samples += Triple(now, load.requests.get(), load.failed.get())
            val long = errorRate(3.0); val short = errorRate(0.25)
            // No requests in a window means no evidence either way: keep the current state.
            val on = if (long.isNaN() || short.isNaN()) firing else long > 14.4 * 0.001 && short > 14.4 * 0.001
            if (on != firing) {
                firing = on
                if (on) { firedAt = now; event("ALERT PAGE: burn rate %.0f over 3 s, %.0f over 0.25 s".format(long / 0.001, short / 0.001)) }
                else event("alert resolves")
            }
            if (now - lastStatus >= 1.0) {
                lastStatus = now
                val r = requestsIn(1.0)
                println("%5.1f s      status: %d requests in the last second, %.0f%% failed".format(now, r.first, 100.0 * r.second / maxOf(1, r.first)))
            }
            Thread.sleep(50)
        }
    }

    private fun requestsIn(window: Double): Pair<Int, Int> {
        val last = samples.last()
        val first = samples.firstOrNull { it.first >= last.first - window } ?: last
        return (last.second - first.second) to (last.third - first.third)
    }

    private fun errorRate(window: Double): Double = requestsIn(window).let { (r, f) -> if (r == 0) Double.NaN else f.toDouble() / r }

    fun stop() { running.set(false); thread.join() }
}

class Fleet(private val dbFile: Path, val lb: Balancer) {
    private val ids = AtomicInteger()

    init {   // if the script itself crashes, don't leave servers running
        Runtime.getRuntime().addShutdownHook(Thread { lb.instances.forEach { it.process.destroy() } })
    }

    fun start(release: String): Instance {
        val java = ProcessHandle.current().info().command().get()
        val p = ProcessBuilder(java, "--enable-native-access=ALL-UNNAMED", "-cp", System.getProperty("java.class.path"),
            "MembersKt", dbFile.toString(), release).redirectErrorStream(true).start()
        val out = p.inputReader()
        val port = out.readLine().removePrefix("PORT ")
        Thread.ofPlatform().daemon().start { out.lines().forEach { } }   // keep its pipe empty
        val i = Instance("$release#${ids.incrementAndGet()}", release, p, URI("http://127.0.0.1:$port"))
        lb.instances += i
        while (!i.inRotation) Thread.sleep(20)          // the balancer has seen /ready answer 200
        return i
    }

    fun stop(i: Instance) {
        ProcessBuilder("kill", "-TERM", i.process.pid().toString()).start().waitFor()
        i.process.waitFor()                             // readiness off, drained, exited
        lb.instances -= i
    }

    /** Replace every instance of one release with the next, one at a time. */
    fun roll(from: String, to: String, bake: Long = 0) {
        for (old in lb.instances.filter { it.release == from }) {
            val fresh = start(to)
            event("  ${fresh.name} in rotation")
            Thread.sleep(bake)
            stop(old)
            event("  ${old.name} drained and stopped")
        }
    }
}

fun upTo(version: Int) = Migrator.load(Path.of("db")).filter { it.version <= version }

fun migrate(dbFile: Path, migrations: List<Migration>) =
    DriverManager.getConnection("jdbc:sqlite:$dbFile?busy_timeout=5000").use { c ->
        Migrator.migrate(c, migrations).forEach {
            event("  applied V${it.version} ${it.description}")
        }
    }

fun main(args: Array<String>) {
    val bad = args.firstOrNull() == "bad"
    val dbFile = Files.createTempFile("members", ".db")
    migrate(dbFile, upTo(3))
    Balancer().use { lb ->
        val fleet = Fleet(dbFile, lb)
        repeat(2) { fleet.start("v1") }
        val load = Load(lb.uri)
        var mark = Triple(0, 0, 0)
        fun step(name: String, action: () -> Unit) {
            event(name)
            action()
            val now = Triple(load.requests.get(), load.failed.get(), load.wrong.get())
            println("        -> %d requests, %d failed, %d wrong reads".format(now.first - mark.first, now.second - mark.second, now.third - mark.third))
            mark = now
        }
        if (!bad) {
            step("0. two v1 instances serving") { Thread.sleep(1000) }
            step("1. expand") { migrate(dbFile, upTo(4)) }
            step("2. roll out v2 (writes both columns)") { fleet.roll("v1", "v2") }
            step("3. backfill full_name, 50 rows per transaction") {
                DriverManager.getConnection("jdbc:sqlite:$dbFile?busy_timeout=5000").use { c ->
                    var batches = 0; var rows = 0
                    while (true) {
                        val n = c.prepareStatement("UPDATE members SET full_name = name WHERE id IN " +
                            "(SELECT id FROM members WHERE full_name IS NULL LIMIT 50)").use { it.executeUpdate() }
                        if (n == 0) break
                        batches++; rows += n; Thread.sleep(20)  // leave room for live traffic between batches
                    }
                    event("  $rows rows in $batches batches")
                }
            }
            step("4. roll out v3 (full_name only)") { fleet.roll("v2", "v3") }
            step("5. contract") { migrate(dbFile, upTo(5)) }
            step("6. v3 serving on the final schema") { Thread.sleep(1000) }
        } else {
            Thread.sleep(1000)                          // let the clients warm up
            val monitor = Monitor(load)
            Thread.sleep(2000)
            event("DEPLOY #42 starts: migration V4 renames name to full_name, then v3 rolls out one instance at a time")
            migrate(dbFile, upTo(3) + Migrator.load(Path.of("bad")))
            val canary = fleet.start("v3")
            event("  ${canary.name} in rotation; pipeline bakes it for 3 s before the next instance")
            while (!monitor.firing) Thread.sleep(20)
            Thread.sleep(1000)
            event("on-call acknowledges the page and declares an incident; deploy #42 paused")
            event("MITIGATION 1: roll back, remove ${canary.name}")
            fleet.stop(canary)
            event("  ${canary.name} stopped; only v1 left")
            Thread.sleep(2000)
            event("errors went UP: v1 can't find column name, and the rollback didn't undo the migration")
            event("MITIGATION 2: roll forward, replace every v1 with v3")
            fleet.roll("v1", "v3")
            while (monitor.firing) Thread.sleep(20)
            Thread.sleep(2000)
            event("incident over: v3 serving, error rate back to 0%")
            monitor.stop()
        }
        load.stop()
        println("TOTAL: ${load.requests.get()} requests, ${load.failed.get()} failed, ${load.wrong.get()} wrong reads")
        load.firstErrors.forEach { println("first errors: $it") }
        lb.instances.toList().forEach { fleet.stop(it) }
    }
}
