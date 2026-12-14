data class Jugs(val small: Int, val big: Int)

fun jugMoves(s: Jugs): List<Jugs> = listOf(
    Jugs(3, s.big), Jugs(s.small, 5), Jugs(0, s.big), Jugs(s.small, 0),     // fill or empty one jug
    minOf(s.small + s.big, 5).let { b -> Jugs(s.small - (b - s.big), b) },   // pour small into big
    minOf(s.small + s.big, 3).let { m -> Jugs(m, s.big - (m - s.small)) },   // pour big into small
)

fun <S> shortestTrace(init: S, next: (S) -> List<S>, isGoal: (S) -> Boolean): List<S>? =
    TODO("breadth-first search with a parent map; rebuild the path from the goal backwards")
