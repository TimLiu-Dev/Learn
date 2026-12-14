import com.sun.net.httpserver.HttpServer
import java.io.BufferedWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.security.SecureRandom
import java.util.Random
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.ceil

// E28 final: two services with traceparent propagation, a JSON-lines span exporter,
// then a histogram-based latency report and an SLO burn-rate alert evaluated over the spans.
//   kotlinc Shop.kt -include-runtime -d shop.jar
//   java -jar shop.jar run spans.jsonl      (serve 3,000 checkouts, export every span)
//   java -jar shop.jar report spans.jsonl   (p50/p90/p99 per span name, then the alert)

data class Ctx(val traceId: String, val spanId: String, val sampled: Boolean) {
    fun header() = "00-$traceId-$spanId-${if (sampled) "01" else "00"}"
}

fun parseTraceparent(h: String?): Ctx? {
    val m = h?.let { Regex("00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})").matchEntire(it) } ?: return null
    val (t, p, f) = m.destructured
    if (t.all { it == '0' } || p.all { it == '0' }) return null
    return Ctx(t, p, f.toInt(16) and 1 == 1)
}

// ---------- exporter: spans go to a queue; one thread writes them as JSON lines ----------
class JsonlExporter(path: Path) : AutoCloseable {
    private val queue = LinkedBlockingQueue<String>()
    private val out: BufferedWriter = Files.newBufferedWriter(path)
    private val writer = Thread.ofPlatform().start {
        while (true) {
            val line = queue.take()
            if (line == "EOF") break
            out.write(line); out.newLine()
        }
        out.close()
    }
    fun export(service: String, name: String, kind: String, ctx: Ctx, parent: String?, startNs: Long, endNs: Long, status: Int) {
        queue += """{"service":"$service","name":"$name","kind":"$kind","trace_id":"${ctx.traceId}","span_id":"${ctx.spanId}",""" +
            """"parent_span_id":${parent?.let { "\"$it\"" }},"start_ns":$startNs,"end_ns":$endNs,""" +
            """"http.response.status_code":$status,"status":"${if (status >= 500) "ERROR" else "UNSET"}"}"""
    }
    override fun close() { queue += "EOF"; writer.join() }
}

val ids = SecureRandom()
fun hex(n: Int) = ByteArray(n).also(ids::nextBytes).toHexString()

fun run(file: Path) {
    val exporter = JsonlExporter(file)
    val client = HttpClient.newBuilder().executor(Executors.newVirtualThreadPerTaskExecutor()).build()
    val served = AtomicInteger()
    val chaos = Random(28)

    fun server(service: String, path: String, handle: (Ctx) -> Int) =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
            executor = Executors.newVirtualThreadPerTaskExecutor()
            createContext(path) { ex ->
                val parent = parseTraceparent(ex.requestHeaders.getFirst("traceparent"))
                val ctx = Ctx(parent?.traceId ?: hex(16), hex(8), parent?.sampled ?: true)
                val start = System.nanoTime()
                val status = handle(ctx)
                ex.sendResponseHeaders(status, -1)
                ex.close()
                exporter.export(service, "GET $path", "SERVER", ctx, parent?.spanId, start, System.nanoTime(), status)
            }
            start()
        }

    // pricing: usually fast; requests 1,200-1,799 hit an "incident": slow and sometimes failing
    val pricing = server("pricing", "/price") { _ ->
        val n = served.incrementAndGet()
        val incident = n in 1200..1799
        val (slow, fail) = synchronized(chaos) {
            (chaos.nextDouble() < if (incident) 0.15 else 0.002) to (chaos.nextDouble() < if (incident) 0.05 else 0.001)
        }
        Thread.sleep(if (slow) 300L else 5L + n % 10)
        if (fail) 500 else 200
    }
    val priceUrl = URI.create("http://127.0.0.1:${pricing.address.port}/price")

    // shop: calls pricing with a client span whose id travels in traceparent
    val shop = server("shop", "/checkout") { ctx ->
        val call = Ctx(ctx.traceId, hex(8), ctx.sampled)
        val start = System.nanoTime()
        val status = client.send(HttpRequest.newBuilder(priceUrl).header("traceparent", call.header()).build(),
            HttpResponse.BodyHandlers.discarding()).statusCode()
        exporter.export("shop", "call pricing", "CLIENT", call, ctx.spanId, start, System.nanoTime(), status)
        if (status >= 500) 502 else 200
    }
    val shopUrl = URI.create("http://127.0.0.1:${shop.address.port}/checkout")

    val t0 = System.nanoTime()
    Executors.newFixedThreadPool(16).use { pool ->              // 16 users clicking "checkout" in a loop
        repeat(3000) { pool.submit { client.send(HttpRequest.newBuilder(shopUrl).build(), HttpResponse.BodyHandlers.discarding()) } }
    }
    shop.stop(0); pricing.stop(0); exporter.close()
    println("served 3000 checkouts in %.1f s; %d spans in %s".format((System.nanoTime() - t0) / 1e9, Files.lines(file).count(), file))
}

// ---------- report: log-linear histograms over the exported spans ----------
class Histo(private val bits: Int = 5) {                         // 32 sub-buckets: a bucket is <= 1/32 wide
    private val sub = 1 shl bits
    private val counts = LongArray(64 * sub)
    var total = 0L; private set
    private fun index(v: Long): Int {
        if (v < sub) return v.toInt()
        val shift = (63 - v.countLeadingZeroBits()) - bits
        return sub + shift * sub + ((v shr shift) - sub).toInt()
    }
    private fun lower(i: Int): Long = if (i < sub) i.toLong() else ((i - sub) % sub + sub).toLong() shl ((i - sub) / sub)
    fun record(v: Long) { counts[index(v)]++; total++ }
    fun percentile(q: Double): Long {
        val rank = ceil(q * total).toLong()
        var seen = 0L
        for (i in counts.indices) { seen += counts[i]; if (seen >= rank) return lower(i) }
        error("empty")
    }
}

data class Span(val service: String, val name: String, val startNs: Long, val micros: Long, val error: Boolean)

fun report(file: Path) {
    fun field(line: String, key: String) = Regex("\"${Regex.escape(key)}\":\"?([^\",}]*)").find(line)!!.groupValues[1]
    val spans = Files.readAllLines(file).map { l ->
        val start = field(l, "start_ns").toLong()
        Span(field(l, "service"), field(l, "name"), start, (field(l, "end_ns").toLong() - start) / 1000, field(l, "status") == "ERROR")
    }
    println("%-24s %6s %8s %8s %8s %8s".format("span", "count", "p50 ms", "p90 ms", "p99 ms", "errors"))
    for ((key, group) in spans.groupBy { "${it.service} ${it.name}" }.toSortedMap()) {
        val h = Histo().also { h -> group.forEach { h.record(it.micros) } }
        println("%-24s %6d %8.1f %8.1f %8.1f %8d".format(key, h.total, h.percentile(0.5) / 1000.0,
            h.percentile(0.9) / 1000.0, h.percentile(0.99) / 1000.0, group.count { it.error }))
    }

    // SLO: 99% of checkouts succeed in under 250 ms. Alert when the error budget burns fast
    // in both a short window (last 300 checkouts) and a long one (last 1,500), as in L59.
    val checkouts = spans.filter { it.service == "shop" && it.name == "GET /checkout" }.sortedBy { it.startNs }
    fun burn(w: List<Span>) = w.count { it.error || it.micros > 250_000 }.toDouble() / w.size / 0.01
    println()
    println("alert CheckoutBurn: burn(last 300) > 10 and burn(last 1500) > 2")
    var firing = false
    for (end in 300..checkouts.size step 300) {
        val short = burn(checkouts.subList(end - 300, end))
        val long = burn(checkouts.subList(maxOf(0, end - 1500), end))
        val now = short > 10 && long > 2
        val p99 = Histo().also { h -> checkouts.subList(end - 300, end).forEach { h.record(it.micros) } }.percentile(0.99) / 1000.0
        val change = if (now != firing) (if (now) "  <- FIRING" else "  <- resolved") else ""
        println("checkouts %4d-%4d  p99 %6.1f ms  burn short %5.1f  long %5.1f%s".format(end - 299, end, p99, short, long, change))
        firing = now
    }
}

fun main(args: Array<String>) {
    val file = Path.of(args.getOrElse(1) { "spans.jsonl" })
    when (args.firstOrNull()) {
        "run" -> run(file)
        "report" -> report(file)
        else -> println("usage: shop run|report [spans.jsonl]")
    }
}
