data class Jugs(val small: Int, val big: Int)

fun jugMoves(s: Jugs): List<Jugs> = listOf(
    Jugs(3, s.big), Jugs(s.small, 5), Jugs(0, s.big), Jugs(s.small, 0),     // fill or empty one jug
    minOf(s.small + s.big, 5).let { b -> Jugs(s.small - (b - s.big), b) },   // pour small into big
    minOf(s.small + s.big, 3).let { m -> Jugs(m, s.big - (m - s.small)) },   // pour big into small
)

fun <S> shortestTrace(init: S, next: (S) -> List<S>, isGoal: (S) -> Boolean): List<S>? {
    val parent = HashMap<S, S?>()
    val queue = ArrayDeque<S>()
    parent[init] = null; queue.add(init)
    while (queue.isNotEmpty()) {
        val s = queue.removeFirst()                       // first in, first out: nearest states first
        if (isGoal(s)) return generateSequence(s) { parent[it] }.toList().reversed()
        for (n in next(s)) if (n !in parent) { parent[n] = s; queue.add(n) }
    }
    return null
}
