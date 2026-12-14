import java.util.PriorityQueue
import kotlin.math.abs

data class Found(val dist: Int, val expanded: Int)

// Cells are (row, col). '#' is a wall. Returns null when the goal is unreachable.
fun aStar(grid: List<String>, start: Pair<Int, Int>, goal: Pair<Int, Int>): Found? {
    fun h(r: Int, c: Int) = abs(r - goal.first) + abs(c - goal.second)
    fun open(r: Int, c: Int) = r in grid.indices && c in grid[r].indices && grid[r][c] != '#'
    TODO("PriorityQueue of (f, h, row, col); g per cell; skip stale polls; stop when the goal is polled")
}
