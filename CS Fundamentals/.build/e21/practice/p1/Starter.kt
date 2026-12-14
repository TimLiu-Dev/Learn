enum class Mode { S, X }

fun canGrant(holders: Map<Int, Mode>, tx: Int, mode: Mode): Boolean =
    TODO("S is compatible with S only; X needs no OTHER holder; your own lock never blocks you")

fun findCycle(waitsFor: Map<Int, Set<Int>>): List<Int>? =
    TODO("depth-first search from every node; a path back to a node on the current path is a cycle")

fun victim(cycle: List<Int>): Int = TODO("the youngest transaction: the highest id")
