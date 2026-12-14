typealias GCounter = Map<String, Long>

fun merge(a: GCounter, b: GCounter): GCounter = (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0L, b[it] ?: 0L) }

fun incrementDelta(state: GCounter, replica: String): GCounter =
    mapOf(replica to (state[replica] ?: 0L) + 1)

fun deltaSince(state: GCounter, acked: GCounter): GCounter =
    state.filter { (k, v) -> v > (acked[k] ?: 0L) }
