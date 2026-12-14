// Floyd–Warshall that also remembers routes: next[i][j] = the first hop on a best route i -> j.
const val INF = Int.MAX_VALUE

fun main() {
    val n = 5
    val edges = listOf(
        Triple(0, 1, 4), Triple(0, 2, 1), Triple(2, 1, 2), Triple(1, 2, -1),
        Triple(1, 3, 1), Triple(2, 3, 5), Triple(3, 0, 2), Triple(4, 0, 7),
    )
    val d = Array(n) { i -> IntArray(n) { j -> if (i == j) 0 else INF } }
    val next = Array(n) { i -> IntArray(n) { j -> if (i == j) j else -1 } }
    for ((u, v, w) in edges) if (w < d[u][v]) { d[u][v] = w; next[u][v] = v }
    for (k in 0 until n) for (i in 0 until n) {
        if (d[i][k] == INF) continue
        for (j in 0 until n)
            if (d[k][j] != INF && d[i][k] + d[k][j] < d[i][j]) {
                d[i][j] = d[i][k] + d[k][j]
                next[i][j] = next[i][k]          // going via k: start the way you'd start towards k
            }
    }
    for ((i, j) in listOf(4 to 3, 0 to 3, 2 to 0, 3 to 4)) {
        if (next[i][j] == -1) { println("$i -> $j: no route"); continue }
        val route = generateSequence(i) { v -> if (v == j) null else next[v][j] }.toList()
        println("$i -> $j: ${route.joinToString(" -> ")}  (cost ${d[i][j]})")
    }
}
