import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class BootstrapTest {
    private fun sample(n: Int, seed: Long): DoubleArray { val r = Random(seed); return DoubleArray(n) { 10 + 5 * r.nextGaussian() } }

    @Test fun `the interval contains the sample's own median`() {
        val xs = sample(100, 1)
        val (lo, hi) = bootstrapCI(xs, ::median, 2000, Random(2))
        assertTrue("[$lo, $hi] should contain ${median(xs)}", lo <= median(xs) && median(xs) <= hi)
    }

    @Test fun `the interval has a real width`() {
        val (lo, hi) = bootstrapCI(sample(100, 1), ::median, 2000, Random(2))
        assertTrue("width was ${hi - lo}; are you resampling with replacement?", hi - lo > 0.5)
    }

    @Test fun `four times the data gives about half the width`() {
        val (lo1, hi1) = bootstrapCI(sample(100, 3), { it.average() }, 2000, Random(4))
        val (lo4, hi4) = bootstrapCI(sample(400, 3), { it.average() }, 2000, Random(4))
        assertEquals("width(100) / width(400)", 2.0, (hi1 - lo1) / (hi4 - lo4), 0.4)
    }

    @Test fun `the same seed gives the same interval`() {
        val xs = sample(50, 5)
        assertEquals(bootstrapCI(xs, ::median, 500, Random(6)), bootstrapCI(xs, ::median, 500, Random(6)))
    }

    @Test fun `identical values give a zero-width interval`() {
        assertEquals(7.0 to 7.0, bootstrapCI(DoubleArray(20) { 7.0 }, ::median, 200, Random(7)))
    }
}
