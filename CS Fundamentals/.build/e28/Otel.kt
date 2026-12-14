import java.util.Random

// A tiny tracer in OpenTelemetry's shape: resource, spans (kind, attributes, events, status),
// a current-span context, an exporter, and logs that carry the trace and span ids.
// Time is a fake clock in ms and ids come from a seeded Random, so every run prints the same.
enum class Kind { INTERNAL, SERVER, CLIENT }
enum class Status { UNSET, ERROR, OK }

class Tracer(private val resource: Map<String, String>, seed: Long) {
    private val random = Random(seed)
    private val current = ThreadLocal<Span?>()      // the "context": which span is active here
    var now = 0L                                    // the fake clock
    val exported = mutableListOf<String>()

    fun hex(bytes: Int) = (1..bytes).joinToString("") { "%02x".format(random.nextInt(256)) }

    inner class Span(val name: String, val kind: Kind, val traceId: String, val parentId: String?) {
        val spanId = hex(8)
        val start = now
        val attributes = linkedMapOf<String, Any>()
        val events = mutableListOf<String>()
        var status = Status.UNSET; private set
        private var description: String? = null
        private var ended = false

        fun setAttribute(key: String, value: Any) { if (!ended) attributes[key] = value }
        fun addEvent(name: String) { if (!ended) events += "\"$name@$now\"" }

        fun setStatus(code: Status, desc: String? = null) {
            if (ended || code == Status.UNSET || status == Status.OK) return   // the spec's three rules
            status = code
            description = if (code == Status.ERROR) desc else null
        }

        fun end() {
            if (ended) return
            ended = true
            val attrs = attributes.entries.joinToString(",") { (k, v) -> "\"$k\":" + if (v is String) "\"$v\"" else "$v" }
            exported += """{"name":"$name","kind":"$kind","trace_id":"$traceId","span_id":"$spanId",""" +
                """"parent_span_id":${parentId?.let { "\"$it\"" }},"start":$start,"end":$now,""" +
                """"status":"$status${description?.let { ": $it" } ?: ""}","attributes":{$attrs},""" +
                """"events":$events}"""
        }
    }

    fun <T> inSpan(name: String, kind: Kind = Kind.INTERNAL, block: (Span) -> T): T {
        val parent = current.get()
        val span = Span(name, kind, parent?.traceId ?: hex(16), parent?.spanId)
        current.set(span)
        try {
            return block(span)
        } catch (e: Exception) {
            span.addEvent("exception: ${e.message}")
            span.setStatus(Status.ERROR, e.message)
            throw e
        } finally {
            span.end()
            current.set(parent)
        }
    }

    fun resourceJson() = resource.entries.joinToString(",", "{\"resource\":{", "}}") { (k, v) -> "\"$k\":\"$v\"" }

    // Log correlation: every log line carries the active trace and span ids
    fun log(level: String, msg: String) {
        val s = current.get()
        println("""{"level":"$level","msg":"$msg","trace_id":"${s?.traceId}","span_id":"${s?.spanId}","service":"${resource["service.name"]}"}""")
    }
}

fun main() {
    val tracer = Tracer(mapOf("service.name" to "shop", "service.version" to "1.4.2"), seed = 7)
    var leaked: Tracer.Span? = null
    println("== logs")
    tracer.inSpan("GET /checkout", Kind.SERVER) { server ->
        server.setAttribute("http.request.method", "GET")
        server.setAttribute("url.path", "/checkout")
        tracer.log("INFO", "checkout started")
        tracer.now += 2
        tracer.inSpan("load cart") { cart ->
            tracer.now += 5
            cart.addEvent("cache miss")
            tracer.now += 30
            cart.setAttribute("cart.items", 3)
        }
        tracer.inSpan("POST /charge", Kind.CLIENT) { charge ->
            tracer.now += 120
            charge.setAttribute("http.response.status_code", 503)
            charge.setStatus(Status.ERROR)                      // 5xx: Error, no description needed
            tracer.log("WARN", "payment service answered 503")
        }
        server.setAttribute("http.response.status_code", 502)
        server.setStatus(Status.ERROR)
        server.setStatus(Status.UNSET)                          // ignored: Unset never overwrites
        tracer.now += 1
        leaked = server
    }
    leaked!!.setAttribute("late", true)                         // ignored: the span has ended
    tracer.inSpan("health check") { h -> h.setStatus(Status.OK); h.setStatus(Status.ERROR, "flaky") }
    println("== one export batch: the resource once, then spans in the order they ended")
    println(tracer.resourceJson())
    tracer.exported.forEach(::println)
}
