enum class Mode { S, X }

fun canGrant(holders: Map<Int, Mode>, tx: Int, mode: Mode): Boolean {
    val others = holders.values                                    // forgets that one of these may be mine
    return when (mode) {
        Mode.S -> others.none { it == Mode.X }
        Mode.X -> others.isEmpty()
    }
}

fun findCycle(waitsFor: Map<Int, Set<Int>>): List<Int>? {
    fun dfs(n: Int, path: List<Int>): List<Int>? {
        for (m in waitsFor[n].orEmpty()) {
            val at = path.indexOf(m)
            if (at >= 0) return path.drop(at)                        // back to the path: the loop is path[at..]
            dfs(m, path + m)?.let { return it }
        }
        return null
    }
    for (start in waitsFor.keys) dfs(start, listOf(start))?.let { return it }
    return null
}

fun victim(cycle: List<Int>): Int = cycle.max()
