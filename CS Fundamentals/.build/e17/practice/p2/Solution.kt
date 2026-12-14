data class Rep(val id: Int, val version: String, val ready: Boolean)

fun nextAction(want: Int, version: String, replicas: List<Rep>): String {
    val (current, old) = replicas.partition { it.version == version }
    val notReadyFirst = compareBy<Rep> { if (it.ready) 1 else 0 }
    if (old.isEmpty()) return when {
        current.size < want -> "start"
        current.size > want -> "stop r${current.minWith(notReadyFirst).id}"
        else -> "wait"
    }
    val victim = old.minWith(notReadyFirst)
    val readyNew = current.count { it.ready }
    val readyOld = old.count { it.ready }
    return when {
        readyNew >= want -> "stop r${victim.id}"                                   // new ones carry the load
        readyOld + readyNew - (if (victim.ready) 1 else 0) >= want -> "stop r${victim.id}"
        replicas.size <= want && current.all { it.ready } -> "start"              // surge by one
        else -> "wait"                                                            // a new one is still warming up
    }
}
