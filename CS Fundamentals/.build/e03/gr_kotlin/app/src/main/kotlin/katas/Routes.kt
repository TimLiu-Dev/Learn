package katas

import java.util.PriorityQueue
import kotlin.math.abs

data class Edge(val from: Int, val to: Int, val weight: Int)

// Lazy Dijkstra from L49: distances from source, null where there's no route. Weights must be >= 0.
fun dijkstra(n: Int, edges: List<Edge>, source: Int): List<Int?> {
    require(edges.all { it.weight >= 0 }) { "Dijkstra needs non-negative weights" }
    val out = List(n) { v -> edges.filter { it.from == v } }
    val dist = arrayOfNulls<Int>(n)
    val settled = BooleanArray(n)
    val pq = PriorityQueue<Pair<Int, Int>>(compareBy { it.first })
    dist[source] = 0
    pq.add(0 to source)
    while (pq.isNotEmpty()) {
        val (d, v) = pq.poll()
        if (settled[v]) continue
        settled[v] = true
        for (e in out[v]) {
            val old = dist[e.to]
            if (old == null || d + e.weight < old) { dist[e.to] = d + e.weight; pq.add(d + e.weight to e.to) }
        }
    }
    return dist.toList()
}

// Floyd–Warshall: every pair at once. Negative edges are fine; a negative cycle is rejected.
fun allPairs(n: Int, edges: List<Edge>): List<List<Int?>> {
    val d = Array(n) { i -> arrayOfNulls<Int>(n).also { it[i] = 0 } }
    for (e in edges) d[e.from][e.to] = minOf(d[e.from][e.to] ?: Int.MAX_VALUE, e.weight)
    for (k in 0 until n) for (i in 0 until n) {
        val ik = d[i][k] ?: continue
        for (j in 0 until n) {
            val kj = d[k][j] ?: continue
            if (d[i][j].let { it == null || ik + kj < it }) d[i][j] = ik + kj
        }
    }
    require((0 until n).none { (d[it][it] ?: 0) < 0 }) { "negative cycle: shortest paths are undefined" }
    return d.map { it.toList() }
}

data class GridRoute(val dist: Int, val expanded: Int)

// A* on a grid of '.' and '#', 4-way unit moves. heuristic = false turns it into Dijkstra.
fun gridRoute(grid: List<String>, start: Pair<Int, Int>, goal: Pair<Int, Int>, heuristic: Boolean = true): GridRoute? {
    fun h(r: Int, c: Int) = if (heuristic) abs(r - goal.first) + abs(c - goal.second) else 0
    val g = HashMap<Pair<Int, Int>, Int>()
    val done = HashSet<Pair<Int, Int>>()
    val pq = PriorityQueue(compareBy<IntArray>({ it[0] }, { it[1] }))   // {f, h, row, col}
    g[start] = 0
    pq.add(intArrayOf(h(start.first, start.second), h(start.first, start.second), start.first, start.second))
    while (pq.isNotEmpty()) {
        val (_, _, r, c) = pq.poll()
        if (!done.add(r to c)) continue
        if (r to c == goal) return GridRoute(g.getValue(goal), done.size)
        for ((nr, nc) in listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)) {
            if (nr !in grid.indices || nc !in grid[nr].indices || grid[nr][nc] == '#') continue
            val ng = g.getValue(r to c) + 1
            if (ng < (g[nr to nc] ?: Int.MAX_VALUE)) { g[nr to nc] = ng; pq.add(intArrayOf(ng + h(nr, nc), h(nr, nc), nr, nc)) }
        }
    }
    return null
}
