import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroverTest {
    @Test fun `one step finds 1 item in 4 with certainty`() {
        assertEquals("P(marked) for N = 4 after 1 step", 1.0, successAfter(2, 3, 1), 1e-12)
    }

    @Test fun `three steps for N = 16 give about 96 percent`() {
        assertEquals(0.9613, successAfter(4, 11, 3), 1e-4)
    }

    @Test fun `too many steps overshoot`() {
        val p = successAfter(4, 11, 6)
        assertTrue("after 6 steps P(marked) should fall below 0.05, was $p", p < 0.05)
    }

    @Test fun `a step keeps the total probability at 1`() {
        val amp = DoubleArray(8) { 1 / Math.sqrt(8.0) }
        repeat(5) { groverStep(amp, 2) }
        assertEquals("sum of amplitude squared", 1.0, amp.sumOf { it * it }, 1e-12)
    }

    @Test fun `the best number of steps grows like the square root of N`() {
        assertEquals("n = 4", 3, iterations(4))
        assertEquals("n = 10", 25, iterations(10))
        assertEquals("n = 20", 804, iterations(20))
    }
}
