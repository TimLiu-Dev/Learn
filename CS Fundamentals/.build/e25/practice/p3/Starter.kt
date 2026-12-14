typealias GCounter = Map<String, Long>

fun merge(a: GCounter, b: GCounter): GCounter = (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0L, b[it] ?: 0L) }

fun incrementDelta(state: GCounter, replica: String): GCounter =
    TODO("a one-entry map: this replica's count after the increment")

fun deltaSince(state: GCounter, acked: GCounter): GCounter =
    TODO("the entries of state that are bigger than in acked")
