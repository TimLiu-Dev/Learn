data class Jugs(val small: Int, val big: Int)

fun jugMoves(s: Jugs): List<Jugs> = listOf(
    Jugs(3, s.big), Jugs(s.small, 5), Jugs(0, s.big), Jugs(s.small, 0),
    minOf(s.small + s.big, 5).let { b -> Jugs(s.small - (b - s.big), b) },
    minOf(s.small + s.big, 3).let { m -> Jugs(m, s.big - (m - s.small)) },
)

// Depth-first: takes from the end of the deque. It finds *a* solution, not the shortest.
fun <S> shortestTrace(init: S, next: (S) -> List<S>, isGoal: (S) -> Boolean): List<S>? {
    val parent = HashMap<S, S?>()
    val stack = ArrayDeque<S>()
    parent[init] = null; stack.add(init)
    while (stack.isNotEmpty()) {
        val s = stack.removeLast()
        if (isGoal(s)) return generateSequence(s) { parent[it] }.toList().reversed()
        for (n in next(s)) if (n !in parent) { parent[n] = s; stack.add(n) }
    }
    return null
}
