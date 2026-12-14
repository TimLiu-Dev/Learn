import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AStarTest {
    // The oracle: plain BFS distances from start (-1 = unreachable).
    private fun bfs(grid: List<String>, start: Pair<Int, Int>): Map<Pair<Int, Int>, Int> {
        val dist = hashMapOf(start to 0)
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            for ((nr, nc) in listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1))
                if (nr in grid.indices && nc in grid[nr].indices && grid[nr][nc] != '#' && (nr to nc) !in dist) {
                    dist[nr to nc] = dist.getValue(r to c) + 1
                    queue.addLast(nr to nc)
                }
        }
        return dist
    }

    @Test fun `start equals goal`() {
        assertEquals(Found(0, 1), aStar(listOf("..."), 0 to 1, 0 to 1))
    }

    @Test fun `a wall forces a detour`() {
        val grid = listOf("..#..", "..#..", ".....")
        assertEquals("down, across the bottom, up", 8, aStar(grid, 0 to 0, 0 to 4)?.dist)
    }

    @Test fun `an unreachable goal gives null`() {
        assertNull(aStar(listOf("..#..", "..#..", "..#.."), 0 to 0, 2 to 4))
    }

    @Test fun `an open grid expands only the path`() {
        val grid = List(20) { ".".repeat(20) }
        assertEquals("ties on f must go to the smaller h", Found(38, 39), aStar(grid, 0 to 0, 19 to 19))
    }

    @Test fun `matches BFS on 200 random grids and never expands past the goal`() {
        val rnd = Random(3)
        repeat(200) { t ->
            val grid = List(8) { String(CharArray(10) { if (rnd.nextInt(10) < 3) '#' else '.' }) }
            val s = rnd.nextInt(8) to rnd.nextInt(10)
            val g = rnd.nextInt(8) to rnd.nextInt(10)
            if (grid[s.first][s.second] == '#' || grid[g.first][g.second] == '#') return@repeat
            val oracle = bfs(grid, s)
            val got = aStar(grid, s, g)
            assertEquals("grid $t ${grid.joinToString("/")} from $s to $g", oracle[g], got?.dist)
            if (got != null) {
                val within = oracle.values.count { it <= got.dist }
                assertTrue("grid $t: expanded ${got.expanded} but only $within cells are that close", got.expanded <= within)
            }
        }
    }
}
