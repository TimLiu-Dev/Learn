import java.util.PriorityQueue
import kotlin.math.abs

data class Found(val dist: Int, val expanded: Int)

// Ordered by h alone (greedy best-first): fast, but the first path it finds may not be the shortest.
fun aStar(grid: List<String>, start: Pair<Int, Int>, goal: Pair<Int, Int>): Found? {
    fun h(r: Int, c: Int) = abs(r - goal.first) + abs(c - goal.second)
    fun open(r: Int, c: Int) = r in grid.indices && c in grid[r].indices && grid[r][c] != '#'
    val g = HashMap<Pair<Int, Int>, Int>()
    val done = HashSet<Pair<Int, Int>>()
    val pq = PriorityQueue(compareBy<IntArray> { it[1] })
    g[start] = 0
    pq.add(intArrayOf(0, h(start.first, start.second), start.first, start.second))
    while (pq.isNotEmpty()) {
        val (_, _, r, c) = pq.poll()
        val cell = r to c
        if (!done.add(cell)) continue
        if (cell == goal) return Found(g.getValue(cell), done.size)
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val nr = r + dr; val nc = c + dc
            if (!open(nr, nc) || (nr to nc) in g) continue
            g[nr to nc] = g.getValue(cell) + 1
            pq.add(intArrayOf(0, h(nr, nc), nr, nc))
        }
    }
    return null
}
