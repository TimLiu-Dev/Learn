import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.SecureRandom
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors

// W3C traceparent: version-traceid-parentid-flags, e.g. 00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01
data class TraceParent(val traceId: String, val parentId: String, val sampled: Boolean) {
    fun header() = "00-$traceId-$parentId-${if (sampled) "01" else "00"}"

    companion object {
        private val HEX = Regex("[0-9a-f]+")
        fun parse(h: String?): TraceParent? {
            if (h == null || h.length < 55) return null
            val version = h.substring(0, 2)
            if (!HEX.matches(version) || version == "ff" || h[2] != '-') return null
            if (version == "00" && h.length != 55) return null            // version 00 has exactly 4 fields
            if (h.length > 55 && h[55] != '-') return null                // a later version may add fields after a dash
            val traceId = h.substring(3, 35); val parentId = h.substring(36, 52); val flags = h.substring(53, 55)
            if (h[35] != '-' || h[52] != '-') return null
            if (!HEX.matches(traceId) || !HEX.matches(parentId) || !HEX.matches(flags)) return null
            if (traceId.all { it == '0' } || parentId.all { it == '0' }) return null
            return TraceParent(traceId, parentId, flags.toInt(16) and 1 == 1)
        }
    }
}

data class SpanRec(val service: String, val name: String, val traceId: String, val spanId: String,
                   val parentId: String?, val start: Long, val end: Long)

val collector = ConcurrentLinkedQueue<SpanRec>()     // stands in for the exporter + backend
val rng = SecureRandom()
fun hex(bytes: Int) = ByteArray(bytes).also(rng::nextBytes).toHexString()

// Run a span: a child of `parent` if there is one, otherwise the root of a new trace
fun <T> span(service: String, name: String, parent: TraceParent?, block: (TraceParent) -> T): T {
    val ctx = TraceParent(parent?.traceId ?: hex(16), hex(8), parent?.sampled ?: true)
    val start = System.nanoTime()
    try { return block(ctx) } finally {
        collector += SpanRec(service, name, ctx.traceId, ctx.parentId, parent?.parentId, start, System.nanoTime())
    }
}

val client: HttpClient = HttpClient.newHttpClient()

fun server(service: String, routes: Map<String, (TraceParent) -> String>): HttpServer =
    HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        executor = Executors.newVirtualThreadPerTaskExecutor()
        for ((path, handler) in routes) createContext(path) { ex: HttpExchange ->
            val incoming = TraceParent.parse(ex.requestHeaders.getFirst("traceparent"))  // invalid -> null -> new trace
            val body = span(service, "GET $path", incoming, handler).toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        start()
    }

val threads = Executors.newVirtualThreadPerTaskExecutor()

// A client span around one HTTP call, started on its own virtual thread; its id travels in the header
fun call(service: String, url: String, ctx: TraceParent): CompletableFuture<String> =
    CompletableFuture.supplyAsync({
        span(service, "call $url", ctx) { child ->
            client.send(HttpRequest.newBuilder(URI.create(url)).header("traceparent", child.header()).build(),
                HttpResponse.BodyHandlers.ofString()).body()
        }
    }, threads)

fun main() {
    val pricing = server("pricing", mapOf(
        "/price" to { _ -> Thread.sleep(15); "12.99" },
        "/stock" to { _ -> Thread.sleep(60); "3 left" }))
    val p = "http://127.0.0.1:${pricing.address.port}"
    val shop = server("shop", mapOf("/checkout" to { ctx ->
        span("shop", "render cart", ctx) { Thread.sleep(5) }
        val price = call("shop", "$p/price", ctx)                    // both calls run in parallel
        val stock = call("shop", "$p/stock", ctx)
        "${price.join()} / ${stock.join()}"
    }))
    val url = URI.create("http://127.0.0.1:${shop.address.port}/checkout")

    fun get(traceparent: String?): String {
        val b = HttpRequest.newBuilder(url)
        if (traceparent != null) b.header("traceparent", traceparent)
        return client.send(b.build(), HttpResponse.BodyHandlers.ofString()).body()
    }

    get(null)                                                         // warm-up, not shown
    collector.clear()
    val caller = TraceParent(hex(16), hex(8), true)
    println("client sends traceparent: ${caller.header()}")
    println("response: ${get(caller.header())}")
    Thread.sleep(50)                                                  // let the last spans land
    printTree(collector.filter { it.traceId == caller.traceId }, caller.parentId)

    println()
    for (bad in listOf(caller.header().uppercase(), "ff" + caller.header().substring(2), "00-" + "0".repeat(32) + caller.header().substring(35))) {
        collector.clear()
        get(bad)
        Thread.sleep(50)
        val root = collector.first { it.parentId == null }
        println("sent ${bad.take(20)}...  -> shop started a new trace ${root.traceId.take(8)}...: ${root.traceId != caller.traceId}")
    }
    shop.stop(0); pricing.stop(0); threads.close()
}

fun printTree(spans: List<SpanRec>, rootParent: String) {
    val byParent = spans.groupBy { it.parentId }
    val t0 = spans.minOf { it.start }
    fun ms(n: Long) = n / 1_000_000.0
    // self time = duration minus the union of the children's intervals (children can overlap)
    fun self(s: SpanRec): Double {
        var covered = 0L; var until = s.start
        for (c in byParent[s.spanId].orEmpty().sortedBy { it.start }) {
            val from = maxOf(c.start, until); val to = minOf(c.end, s.end)
            if (to > from) { covered += to - from; until = to }
        }
        return ms(s.end - s.start - covered)
    }
    println("%-28s %7s %7s %7s".format("span", "start", "dur ms", "self ms"))
    fun walk(s: SpanRec, depth: Int) {
        println("%-28s %7.1f %7.1f %7.1f".format("  ".repeat(depth) + "${s.service}: ${s.name.replace(Regex("http://[^/]+"), "")}",
            ms(s.start - t0), ms(s.end - s.start), self(s)))
        byParent[s.spanId].orEmpty().sortedBy { it.start }.forEach { walk(it, depth + 1) }
    }
    byParent[rootParent].orEmpty().forEach { walk(it, 0) }
    // the critical path: from the root, keep following the child that finished last
    val path = generateSequence(byParent[rootParent]?.single()) { s -> byParent[s.spanId]?.maxByOrNull { it.end } }.toList()
    println("critical path: " + path.joinToString(" -> ") { it.name.replace(Regex("http://[^/]+"), "") })
    val slow = path.maxBy { self(it) }
    println("slowest span on it: ${slow.service} ${slow.name.replace(Regex("http://[^/]+"), "")}, self %.1f ms".format(self(slow)))
}
