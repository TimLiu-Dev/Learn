import java.util.PriorityQueue
import kotlin.math.abs

// A* vs Dijkstra on a grid: 4-way moves, each step costs 1, '#' is a wall.
val map = listOf(
    "....................",
    "....................",
    "..S.........#.......",
    "............#.......",
    "............#.......",
    "............#....G..",
    "............#.......",
    "........#####.......",
    "....................",
    "....................",
)
val rows = map.size
val cols = map[0].length
fun find(ch: Char): Int { val r = map.indexOfFirst { ch in it }; return r * cols + map[r].indexOf(ch) }

class Result(val dist: Int, val expanded: Set<Int>, val path: List<Int>)

// One search, two behaviours: h = { 0 } is Dijkstra; Manhattan distance makes it A*.
fun search(start: Int, goal: Int, h: (Int) -> Int): Result {
    val g = IntArray(rows * cols) { Int.MAX_VALUE }        // best known cost from start
    val parent = IntArray(rows * cols) { -1 }
    val expanded = linkedSetOf<Int>()
    // Queue entries are {f = g + h, h, cell}; ties on f go to the cell nearer the goal.
    val pq = PriorityQueue(compareBy<IntArray>({ it[0] }, { it[1] }, { it[2] }))
    g[start] = 0
    pq.add(intArrayOf(h(start), h(start), start))
    while (pq.isNotEmpty()) {
        val cell = pq.poll()[2]
        if (!expanded.add(cell)) continue                  // stale entry
        if (cell == goal) break                            // polled, so final: stop early
        val r = cell / cols; val c = cell % cols
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val nr = r + dr; val nc = c + dc
            if (nr !in 0 until rows || nc !in 0 until cols || map[nr][nc] == '#') continue
            val next = nr * cols + nc
            if (g[cell] + 1 < g[next]) {                   // relax, exactly as in Dijkstra
                g[next] = g[cell] + 1
                parent[next] = cell
                pq.add(intArrayOf(g[next] + h(next), h(next), next))
            }
        }
    }
    val path = generateSequence(goal) { parent[it].takeIf { p -> p != -1 } }.toList().reversed()
    return Result(g[goal], expanded, path)
}

fun draw(res: Result): List<String> = List(rows) { r ->
    String(CharArray(cols) { c ->
        val cell = r * cols + c
        when {
            map[r][c] != '.' -> map[r][c]
            cell in res.path -> '*'
            cell in res.expanded -> 'o'
            else -> '.'
        }
    })
}

fun main() {
    val s = find('S'); val t = find('G')
    val manhattan = { v: Int -> abs(v / cols - t / cols) + abs(v % cols - t % cols) }
    val dijkstra = search(s, t) { 0 }
    val astar = search(s, t, manhattan)
    println("dijkstra: distance ${dijkstra.dist}, expanded ${dijkstra.expanded.size} cells")
    println("a-star:   distance ${astar.dist}, expanded ${astar.expanded.size} cells")
    println("dijkstra".padEnd(cols + 3) + "a-star")
    draw(dijkstra).zip(draw(astar)).forEach { (a, b) -> println("$a   $b") }
}
