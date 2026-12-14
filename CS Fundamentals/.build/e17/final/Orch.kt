// A mini orchestrator. Three roles in one file:
//   java -cp orch.jar OrchKt run desired.properties   control loop + round-robin proxy
//   java -cp orch.jar OrchKt replica v1               one replica of a tiny HTTP service (the loop starts these)
//   java -cp orch.jar OrchKt load URL SECONDS         a load script that counts failed requests
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.system.exitProcess

val client: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(300)).build()

fun get(url: String, timeoutMs: Long): HttpResponse<String> = client.send(
    HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(timeoutMs)).build(), HttpResponse.BodyHandlers.ofString())

fun reply(ex: HttpExchange, code: Int, body: String) {
    val bytes = body.toByteArray()
    ex.sendResponseHeaders(code, bytes.size.toLong())
    ex.responseBody.use { it.write(bytes) }
}

// ---------------- replica ----------------
fun replica(version: String) {
    val bornAt = System.nanoTime()
    val stopping = AtomicBoolean(false)
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.executor = Executors.newVirtualThreadPerTaskExecutor()
    server.createContext("/") { ex -> Thread.sleep(5); reply(ex, 200, "hello from $version\n") }   // 5 ms of "work"
    server.createContext("/ready") { ex ->
        val warm = System.nanoTime() - bornAt > 500_000_000                    // 0.5 s warm-up
        if (warm && !stopping.get()) reply(ex, 200, "ready\n") else reply(ex, 503, "not ready\n")
    }
    Runtime.getRuntime().addShutdownHook(Thread { stopping.set(true); server.stop(1) })  // SIGTERM: finish in-flight work
    server.start()
    println("PORT ${server.address.port}")
    ProcessHandle.current().parent().ifPresent { it.onExit().thenRun { Runtime.getRuntime().halt(0) } }  // orphaned: stop
    Thread.sleep(300_000)                                                         // and never outlive 5 minutes
    exitProcess(0)
}

// ---------------- orchestrator ----------------
class Rep(val id: Int, val version: String, val process: Process) {
    @Volatile var port = 0
    var ready = false
    var announced = false
    var drainingSince = -1L
    var stopping = false
    init {
        thread(isDaemon = true) {
            process.inputStream.bufferedReader().forEachLine { if (it.startsWith("PORT ")) port = it.substring(5).toInt() }
        }
    }
}

class Orchestrator(private val desiredFile: Path) {
    private val reps = CopyOnWriteArrayList<Rep>()
    @Volatile var pool: List<Rep> = emptyList()                // what the proxy may route to
    private var nextId = 1
    private var failures = 0
    private var notBefore = 0L
    private val t0 = System.nanoTime()
    private fun now() = (System.nanoTime() - t0) / 1_000_000
    fun log(msg: String) = println("%5.1fs  %s".format(now() / 1000.0, msg))

    fun desired(): Pair<Int, String> {
        val p = Properties().apply { Files.newBufferedReader(desiredFile).use { load(it) } }
        return p.getProperty("replicas").trim().toInt() to p.getProperty("version").trim()
    }

    private fun probe(r: Rep) = r.port > 0 && try {
        get("http://127.0.0.1:${r.port}/ready", 200).statusCode() == 200
    } catch (e: IOException) { false }

    /** One pass of the control loop. Returns false once everything is stopped and nothing is wanted. */
    fun tick(): Boolean {
        val (want, version) = desired()
        // 1. Observe.
        for (r in reps.filter { !it.process.isAlive }) {
            reps.remove(r)
            if (r.stopping) { log("r${r.id} ${r.version} exited"); continue }
            failures++
            val delay = minOf(500L shl (failures - 1), 4000L)
            notBefore = now() + delay
            log("r${r.id} ${r.version} died (exit ${r.process.exitValue()}); next start in $delay ms")
        }
        for (r in reps.filter { !it.stopping }) r.ready = probe(r)
        for (r in reps.filter { it.ready && !it.announced }) { r.announced = true; failures = 0; log("r${r.id} ${r.version} ready on port ${r.port}") }
        for (r in reps.filter { it.drainingSince >= 0 && !it.stopping && now() - it.drainingSince >= 300 }) {
            r.stopping = true; r.process.destroy(); log("SIGTERM r${r.id}")       // drained for 0.3 s: stop it
        }
        val newPool = reps.filter { it.ready && it.drainingSince < 0 && !it.stopping }
        if (newPool.map { it.id } != pool.map { it.id }) log("pool " + newPool.map { "r${it.id} ${it.version}" })
        pool = newPool
        if (want == 0 && reps.isEmpty()) return false

        // 2. Act: the Supervisor's rules, but "stop" means drain first.
        val active = reps.filter { it.drainingSince < 0 && !it.stopping }
        val current = active.filter { it.version == version }
        val old = active.filter { it.version != version }
        val readyNew = current.count { it.ready }
        val readyOld = old.count { it.ready }
        if (old.isEmpty()) {
            if (current.size < want && now() >= notBefore) start(version)
            else if (current.size > want) drain(current.minBy { if (it.ready) 1 else 0 })
            return true
        }
        val victim = old.minBy { if (it.ready) 1 else 0 }
        when {
            readyNew >= want -> drain(victim)
            readyOld + readyNew - (if (victim.ready) 1 else 0) >= want -> drain(victim)
            current.size + old.size <= want && current.all { it.ready } && now() >= notBefore -> start(version)
        }
        return true
    }

    private fun start(version: String) {
        val self = listOf(ProcessHandle.current().info().command().get(), "-cp", System.getProperty("java.class.path"), "OrchKt")
        val r = Rep(nextId++, version, ProcessBuilder(self + listOf("replica", version)).redirectErrorStream(true).start())
        reps += r
        log("start r${r.id} $version (pid ${r.process.pid()})")
    }

    private fun drain(r: Rep) {
        r.drainingSince = now()
        pool = pool - r                                            // no new requests from now on
        log("drain r${r.id} ${r.version}")
    }

    fun stopAll() = reps.forEach { it.process.destroyForcibly() }
}

fun run(desiredFile: Path, proxyPort: Int) {
    val orch = Orchestrator(desiredFile)
    val rr = AtomicInteger()
    val retried = AtomicInteger()
    val proxy = HttpServer.create(InetSocketAddress("127.0.0.1", proxyPort), 0)
    proxy.executor = Executors.newVirtualThreadPerTaskExecutor()
    proxy.createContext("/") { ex ->
        val backends = orch.pool
        var answer: HttpResponse<String>? = null
        for (attempt in 1..3) {                                    // GET is idempotent, so a retry is safe
            if (backends.isEmpty()) break
            val r = backends[Math.floorMod(rr.getAndIncrement(), backends.size)]
            try { answer = get("http://127.0.0.1:${r.port}${ex.requestURI}", 1000); break }
            catch (e: IOException) { retried.incrementAndGet() }
        }
        if (answer == null) reply(ex, 502, "no healthy replica\n") else reply(ex, answer.statusCode(), answer.body())
    }
    proxy.start()
    orch.log("proxy on http://127.0.0.1:$proxyPort/")
    val deadline = System.nanoTime() + 300_000_000_000L           // stop by itself after 5 minutes at most
    try {
        while (orch.tick() && System.nanoTime() < deadline) Thread.sleep(100)
    } finally {
        proxy.stop(0)
        orch.stopAll()
        orch.log("orchestrator stopped; proxy retried ${retried.get()} request(s)")
    }
}

// ---------------- load script ----------------
fun load(url: String, seconds: Int) {
    val ok = AtomicInteger()
    val failed = AtomicInteger()
    val byVersion = ConcurrentHashMap<String, AtomicInteger>()
    val end = System.nanoTime() + seconds * 1_000_000_000L
    val workers = List(4) {
        thread {
            while (System.nanoTime() < end) {
                try {
                    val r = get(url, 2000)
                    if (r.statusCode() == 200) {
                        ok.incrementAndGet()
                        byVersion.computeIfAbsent(r.body().trim().substringAfterLast(' ')) { AtomicInteger() }.incrementAndGet()
                    } else failed.incrementAndGet()
                } catch (e: Exception) { failed.incrementAndGet() }
            }
        }
    }
    for (s in 1..seconds) {
        Thread.sleep(1000)
        val snapshot = byVersion.toSortedMap().mapValues { it.value.get() }
        println("t=%2ds  ok %5d  failed %d  %s".format(s, snapshot.values.sum(), failed.get(), snapshot))
    }
    workers.forEach { it.join() }
    println("total: ${ok.get() + failed.get()} requests, ${failed.get()} failed")
}

fun main(args: Array<String>) {
    when (args.getOrNull(0)) {
        "replica" -> replica(args[1])
        "run" -> run(Path.of(args[1]), args.getOrNull(2)?.toInt() ?: 18080)
        "load" -> load(args[1], args[2].toInt())
        else -> { System.err.println("usage: run FILE [PORT] | replica VERSION | load URL SECONDS"); exitProcess(2) }
    }
}
