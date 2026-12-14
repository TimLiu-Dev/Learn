import java.util.ArrayDeque

// Edmonds–Karp: Ford–Fulkerson where each augmenting path is a shortest one (BFS).
// The network is algs4's tinyFN.txt: 6 vertices, 8 edges, source 0, sink 5.
val pipes = listOf(
    Triple(0, 1, 2), Triple(0, 2, 3), Triple(1, 3, 3), Triple(1, 4, 1),
    Triple(2, 3, 1), Triple(2, 4, 1), Triple(3, 5, 2), Triple(4, 5, 3),
)

class Network(val n: Int) {
    val residual = Array(n) { IntArray(n) }            // capacity still usable, u -> v
    val adj = List(n) { linkedSetOf<Int>() }           // neighbours in both directions
    fun add(u: Int, v: Int, cap: Int) {
        residual[u][v] += cap
        adj[u] += v; adj[v] += u                       // v -> u starts at 0: room to undo later
    }

    // BFS in the residual graph; parent[v] = the vertex before v on a shortest path.
    fun bfs(s: Int, t: Int): IntArray? {
        val parent = IntArray(n) { -1 }
        parent[s] = s
        val queue = ArrayDeque(listOf(s))
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in adj[u]) if (parent[v] == -1 && residual[u][v] > 0) {
                parent[v] = u
                if (v == t) return parent
                queue.addLast(v)
            }
        }
        return null                                    // t unreachable: the flow is maximum
    }

    fun maxFlow(s: Int, t: Int, log: Boolean = false): Int {
        var flow = 0
        while (true) {
            val parent = bfs(s, t) ?: return flow
            val path = generateSequence(t) { if (it == s) null else parent[it] }.toList().reversed()
            val push = path.zipWithNext().minOf { (u, v) -> residual[u][v] }   // the bottleneck
            for ((u, v) in path.zipWithNext()) {
                residual[u][v] -= push
                residual[v][u] += push                 // allow a later path to cancel this flow
            }
            flow += push
            if (log) println("augment ${path.joinToString("->")}  by $push  (flow $flow)")
        }
    }

    // After maxFlow: the vertices still reachable from s in the residual graph.
    fun sourceSide(s: Int): Set<Int> {
        val seen = linkedSetOf(s)
        val queue = ArrayDeque(listOf(s))
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in adj[u]) if (residual[u][v] > 0 && seen.add(v)) queue.addLast(v)
        }
        return seen
    }
}

fun main() {
    val net = Network(6)
    for ((u, v, c) in pipes) net.add(u, v, c)
    val flow = net.maxFlow(0, 5, log = true)
    val side = net.sourceSide(0)
    val cut = pipes.filter { (u, v, _) -> u in side && v !in side }
    println("max flow: $flow")
    println("source side of the min cut: ${side.sorted()}")
    println("cut edges: ${cut.map { (u, v, c) -> "$u->$v ($c)" }}, capacity ${cut.sumOf { it.third }}")
}
