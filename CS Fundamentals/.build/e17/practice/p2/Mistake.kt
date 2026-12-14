data class Rep(val id: Int, val version: String, val ready: Boolean)

// Stops an old replica as soon as a new one exists, ready or not.
fun nextAction(want: Int, version: String, replicas: List<Rep>): String {
    val (current, old) = replicas.partition { it.version == version }
    if (old.isEmpty()) return when {
        current.size < want -> "start"
        current.size > want -> "stop r${current.minBy { if (it.ready) 1 else 0 }.id}"
        else -> "wait"
    }
    return if (replicas.size > want) "stop r${old.first().id}" else "start"
}
