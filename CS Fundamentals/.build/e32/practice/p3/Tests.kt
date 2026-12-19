import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PercentileTest {
    private val oneToHundred = DoubleArray(100) { (it + 1).toDouble() }

    @Test fun `percentiles of 1 to 100`() {
        assertEquals("p50", 50.0, percentile(oneToHundred, 0.50), 0.0)
        assertEquals("p99", 99.0, percentile(oneToHundred, 0.99), 0.0)
        assertEquals("p100 is the max", 100.0, percentile(oneToHundred, 1.0), 0.0)
        assertEquals("p0 is the min", 1.0, percentile(oneToHundred, 0.0), 0.0)
    }

    @Test fun `one slow request moves the max, not the median`() {
        val ms = doubleArrayOf(10.0, 11.0, 12.0, 13.0, 1000.0)
        assertEquals("p50", 12.0, percentile(ms, 0.5), 0.0)
        assertEquals("p80", 13.0, percentile(ms, 0.8), 0.0)
        assertEquals("p81", 1000.0, percentile(ms, 0.81), 0.0)
    }

    @Test fun `the caller's array is not reordered`() {
        val ms = doubleArrayOf(30.0, 10.0, 20.0)
        percentile(ms, 0.5)
        assertArrayEquals(doubleArrayOf(30.0, 10.0, 20.0), ms, 0.0)
    }

    @Test fun `an SLO on p99`() {
        val ms = DoubleArray(1000) { if (it < 985) 50.0 else 900.0 }   // 1.5% of requests are slow
        assertTrue("p90 <= 300 ms", meetsSlo(ms, 0.90, 300.0))
        assertFalse("p99 <= 300 ms", meetsSlo(ms, 0.99, 300.0))
    }
}
