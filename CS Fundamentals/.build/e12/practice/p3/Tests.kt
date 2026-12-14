import org.junit.Assert.assertEquals
import org.junit.Test

class GreedyTest {
    private fun p(x: Double, y: Double) = doubleArrayOf(x, y)
    // A path 0 - 1 - 2 - 3 along the x axis.
    private val line = listOf(p(0.0, 0.0), p(1.0, 0.0), p(2.0, 0.0), p(3.0, 0.0))
    private val path = mapOf(0 to listOf(1), 1 to listOf(0, 2), 2 to listOf(1, 3), 3 to listOf(2))

    @Test fun `walks all the way to the nearest node`() {
        assertEquals(3, greedy(path, line, 0, p(3.2, 0.0)))
    }

    @Test fun `stops at once when the start is already nearest`() {
        assertEquals(0, greedy(path, line, 0, p(-1.0, 0.0)))
    }

    @Test fun `can get stuck in a local minimum`() {
        // 0 links to 1 and 2. Node 3 is nearest to q, but only 2 links to it, and 2 looks worse than 1.
        val pts = listOf(p(0.0, 0.0), p(4.0, 1.0), p(0.0, 3.0), p(5.0, 5.0))
        val g = mapOf(0 to listOf(1, 2), 1 to listOf(0), 2 to listOf(0, 3), 3 to listOf(2))
        assertEquals("greedy settles on 1; the true nearest is 3", 1, greedy(g, pts, 0, p(5.0, 4.0)))
    }

    @Test fun `recall counts how much of the truth was found`() {
        assertEquals(2.0 / 3, recallAtK(listOf(4, 2, 9), listOf(2, 4, 7)), 1e-9)
        assertEquals(1.0, recallAtK(listOf(7, 4, 2), listOf(2, 4, 7)), 1e-9)
    }
}
