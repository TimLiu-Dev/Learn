import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class ShapesTest {
    @Test fun `mean and variance of a small sample`() {
        val (m, v) = meanAndVariance(doubleArrayOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertEquals("mean", 5.0, m, 1e-12)
        assertEquals("sample variance divides by n - 1 = 7", 32.0 / 7, v, 1e-12)
    }

    @Test fun `exponential with rate 2 has mean a half and variance a quarter`() {
        val rnd = Random(1)
        val (m, v) = meanAndVariance(DoubleArray(100_000) { exponential(rnd, 2.0) })
        assertEquals("mean", 0.5, m, 0.01)
        assertEquals("variance", 0.25, v, 0.01)
    }

    @Test fun `exponential waits are never negative`() {
        val rnd = Random(2)
        assertTrue(DoubleArray(10_000) { exponential(rnd, 1.0) }.all { it >= 0 })
    }

    @Test fun `geometric with p one fifth takes 5 trials on average`() {
        val rnd = Random(3)
        val (m, v) = meanAndVariance(DoubleArray(100_000) { geometric(rnd, 0.2).toDouble() })
        assertEquals("mean = 1/p", 5.0, m, 0.1)
        assertEquals("variance = (1 - p)/p²", 20.0, v, 0.8)
    }

    @Test fun `a certain success takes exactly one trial`() {
        assertEquals(1, geometric(Random(4), 1.0))
    }
}
