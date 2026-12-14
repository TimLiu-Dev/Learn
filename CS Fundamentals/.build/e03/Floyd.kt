// Floyd–Warshall: shortest distances between every pair, negative edges allowed.
const val INF = Int.MAX_VALUE

fun floydWarshall(n: Int, edges: List<Triple<Int, Int, Int>>): Array<IntArray> {
    val d = Array(n) { i -> IntArray(n) { j -> if (i == j) 0 else INF } }
    for ((u, v, w) in edges) d[u][v] = minOf(d[u][v], w)
    for (k in 0 until n)                 // allow k as a stop-over, on top of 0..k-1
        for (i in 0 until n) {
            if (d[i][k] == INF) continue     // no route i -> k: nothing to improve (and no overflow)
            for (j in 0 until n)
                if (d[k][j] != INF && d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j]
        }
    return d
}

fun show(d: Array<IntArray>) {
    println("     " + d.indices.joinToString("") { "%4d".format(it) })
    d.forEachIndexed { i, row -> println("%4d ".format(i) + row.joinToString("") { if (it == INF) "   ." else "%4d".format(it) }) }
}

fun main() {
    val edges = listOf(
        Triple(0, 1, 4), Triple(0, 2, 1), Triple(2, 1, 2), Triple(1, 2, -1),
        Triple(1, 3, 1), Triple(2, 3, 5), Triple(3, 0, 2), Triple(4, 0, 7),
    )
    val d = floydWarshall(5, edges)
    show(d)
    println("negative cycle: ${d.indices.any { d[it][it] < 0 }}")

    val d2 = floydWarshall(5, edges + Triple(3, 1, -4))   // 1 -> 3 -> 1 now costs 1 - 4 = -3
    println("after adding 3 -> 1 (-4):")
    println("diagonal: ${d2.indices.map { d2[it][it] }}")
    println("negative cycle: ${d2.indices.any { d2[it][it] < 0 }}")
}
