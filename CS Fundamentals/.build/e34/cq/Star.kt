fun main() {
    val n = 6
    // A star: vertex 0 is joined to every other vertex, and nothing else.
    val adj = Array(n) { u -> BooleanArray(n) { v -> u != v && (u == 0 || v == 0) } }
    var best = 0
    for (m in 0 until (1 shl n)) {
        val s = (0 until n).filter { m shr it and 1 == 1 }
        if (s.all { u -> s.all { v -> !adj[u][v] } }) best = maxOf(best, s.size)
    }
    println("$best ${n - best}")
}
