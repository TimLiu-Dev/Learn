typealias GCounter = Map<String, Long>

fun merge(a: GCounter, b: GCounter): GCounter = (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0L, b[it] ?: 0L) }

// Sends the change (+1) instead of the new value.
fun incrementDelta(state: GCounter, replica: String): GCounter = mapOf(replica to 1L)

fun deltaSince(state: GCounter, acked: GCounter): GCounter =
    state.filter { (k, v) -> v > (acked[k] ?: 0L) }
