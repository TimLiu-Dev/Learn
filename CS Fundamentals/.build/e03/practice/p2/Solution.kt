import java.util.PriorityQueue
import kotlin.math.abs

data class Found(val dist: Int, val expanded: Int)

// Cells are (row, col). '#' is a wall. Returns null when the goal is unreachable.
fun aStar(grid: List<String>, start: Pair<Int, Int>, goal: Pair<Int, Int>): Found? {
    fun h(r: Int, c: Int) = abs(r - goal.first) + abs(c - goal.second)
    fun open(r: Int, c: Int) = r in grid.indices && c in grid[r].indices && grid[r][c] != '#'
    val g = HashMap<Pair<Int, Int>, Int>()                 // best known cost from start
    val done = HashSet<Pair<Int, Int>>()
    val pq = PriorityQueue(compareBy<IntArray>({ it[0] }, { it[1] }))   // {f, h, row, col}
    g[start] = 0
    pq.add(intArrayOf(h(start.first, start.second), h(start.first, start.second), start.first, start.second))
    while (pq.isNotEmpty()) {
        val (_, _, r, c) = pq.poll()
        val cell = r to c
        if (!done.add(cell)) continue                      // stale
        if (cell == goal) return Found(g.getValue(cell), done.size)
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val nr = r + dr; val nc = c + dc
            if (!open(nr, nc)) continue
            val ng = g.getValue(cell) + 1
            if (ng < (g[nr to nc] ?: Int.MAX_VALUE)) {
                g[nr to nc] = ng
                pq.add(intArrayOf(ng + h(nr, nc), h(nr, nc), nr, nc))
            }
        }
    }
    return null
}
