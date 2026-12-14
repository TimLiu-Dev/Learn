fun main() {
    // algs4's tinyFN: source 0, sink 5
    val cap = Array(6) { IntArray(6) }
    for ((u, v, c) in listOf(Triple(0, 1, 2), Triple(0, 2, 3), Triple(1, 3, 3), Triple(1, 4, 1),
                             Triple(2, 3, 1), Triple(2, 4, 1), Triple(3, 5, 2), Triple(4, 5, 3))) cap[u][v] = c
    var flow = 0
    while (true) {
        val parent = IntArray(6) { -1 }.also { it[0] = 0 }
        val queue = ArrayDeque(listOf(0))
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in 0 until 6) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v) }
        }
        if (parent[5] == -1) break
        var push = Int.MAX_VALUE
        var v = 5
        while (v != 0) { push = minOf(push, cap[parent[v]][v]); v = parent[v] }
        v = 5
        while (v != 0) { cap[parent[v]][v] -= push; v = parent[v] }   // no reverse edge added
        flow += push
    }
    println(flow)
}
