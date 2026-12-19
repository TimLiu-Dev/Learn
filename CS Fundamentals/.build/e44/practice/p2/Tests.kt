import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CompareTest {
    private val a = doubleArrayOf(10.0, 12.0, 14.0, 12.0)
    private val b = doubleArrayOf(11.0, 11.5, 12.5, 13.0)

    @Test fun `mean and sample variance`() {
        assertEquals(12.0, mean(a), 1e-12)
        assertEquals("divide by n - 1", 8.0 / 3, variance(a), 1e-12)
    }

    @Test fun `the interval for the difference`() {
        val half = 1.96 * Math.sqrt(8.0 / 3 / 4 + variance(b) / 4)
        assertArrayEquals(doubleArrayOf(-0.0 - half, 0.0 + half), diffCi(a, b), 1e-9)
    }

    @Test fun `a small noisy gap is not a verdict`() {
        assertEquals("no clear difference", verdict(a, b))
    }

    @Test fun `a consistent gap is`() {
        val slow = doubleArrayOf(14.8, 14.7, 14.9, 14.8, 14.7, 14.8)
        val fast = doubleArrayOf(7.8, 7.9, 7.8, 7.8, 7.9, 7.8)
        assertEquals("a slower", verdict(slow, fast))
        assertEquals("a faster", verdict(fast, slow))
        val close = doubleArrayOf(7.9, 8.0, 7.9, 7.9, 8.0, 7.9)
        assertEquals("a 0.1 ms gap with tiny spread is still real", "a slower", verdict(close, fast))
    }
}
