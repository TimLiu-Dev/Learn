// Service discovery: instances register and heartbeat; the registry forgets anyone silent for longer than the TTL.
// Liveness (still heartbeating?) and readiness (send me traffic?) are separate questions.
class Registry(private val ttlMs: Long, private val clock: () -> Long) {
    private class Entry(val address: String, var lastBeat: Long, var ready: Boolean)
    private val entries = sortedMapOf<String, Entry>()

    fun register(id: String, address: String) { entries[id] = Entry(address, clock(), ready = false) }
    fun heartbeat(id: String, ready: Boolean) = entries[id]?.let { it.lastBeat = clock(); it.ready = ready }
    fun deregister(id: String) { entries.remove(id) }

    fun lookup(): List<String> {
        val now = clock()
        val expired = entries.filterValues { now - it.lastBeat > ttlMs }.keys
        expired.forEach { println("        evict $it: silent for ${(now - entries.getValue(it).lastBeat) / 1000.0} s") }
        entries.keys.removeAll(expired)
        return entries.values.filter { it.ready }.map { it.address }
    }
}

class RoundRobin(private val registry: Registry) {
    private var next = 0
    fun pick(): String? = registry.lookup().let { if (it.isEmpty()) null else it[next++ % it.size] }
}

fun main() {
    var now = 0L                                       // a fake clock (L11): the test controls time
    val registry = Registry(ttlMs = 3000) { now }
    val lb = RoundRobin(registry)
    fun at(seconds: Double, what: String, action: () -> Unit = {}) {
        now = (seconds * 1000).toLong(); action()
        println("t=%.1f  %-34s lookup %s".format(seconds, what, registry.lookup()))
    }
    at(0.0, "a, b, c register (warming up)") { listOf("a", "b", "c").forEach { registry.register(it, "$it:8080") } }
    at(1.0, "all three heartbeat, ready") { listOf("a", "b", "c").forEach { registry.heartbeat(it, ready = true) } }
    println("        round robin: " + List(4) { lb.pick() })
    at(2.0, "b heartbeats NOT ready (draining)") { registry.heartbeat("a", true); registry.heartbeat("b", false) }
    at(3.0, "a, b heartbeat; c is silent") { registry.heartbeat("a", true); registry.heartbeat("b", false) }
    at(4.5, "a, b heartbeat; c still silent") { registry.heartbeat("a", true); registry.heartbeat("b", false) }
    at(5.0, "b deregisters on shutdown") { registry.deregister("b") }
    println("        round robin: " + List(3) { lb.pick() })
}
