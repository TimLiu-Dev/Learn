import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class RectSumTest {
    private val g = arrayOf(intArrayOf(3, 0, 1, 4), intArrayOf(5, 6, 3, 2), intArrayOf(1, 2, 0, 1))

    @Test fun `a middle rectangle`() {
        assertEquals("rows [1, 3) x cols [1, 3) = 6 + 3 + 2 + 0", 11L, RectSum(g).sum(1, 1, 3, 3))
    }

    @Test fun `the whole grid and a single cell`() {
        assertEquals(28L, RectSum(g).sum(0, 0, 3, 4))
        assertEquals("cell (1, 2)", 3L, RectSum(g).sum(1, 2, 2, 3))
    }

    @Test fun `an empty rectangle is 0`() {
        assertEquals(0L, RectSum(g).sum(2, 1, 2, 4))
    }

    @Test fun `big values don't overflow`() {
        val big = Array(3) { IntArray(3) { Int.MAX_VALUE } }
        assertEquals(9L * Int.MAX_VALUE, RectSum(big).sum(0, 0, 3, 3))
    }

    @Test fun `agrees with a double loop on random grids`() {
        val rnd = Random(4)
        repeat(300) {
            val rows = rnd.nextInt(1, 7); val cols = rnd.nextInt(1, 7)
            val grid = Array(rows) { IntArray(cols) { rnd.nextInt(-9, 10) } }
            val r1 = rnd.nextInt(0, rows + 1); val r2 = rnd.nextInt(r1, rows + 1)
            val c1 = rnd.nextInt(0, cols + 1); val c2 = rnd.nextInt(c1, cols + 1)
            var expected = 0L
            for (r in r1 until r2) for (c in c1 until c2) expected += grid[r][c]
            assertEquals("rows [$r1, $r2) x cols [$c1, $c2)", expected, RectSum(grid).sum(r1, c1, r2, c2))
        }
    }
}
