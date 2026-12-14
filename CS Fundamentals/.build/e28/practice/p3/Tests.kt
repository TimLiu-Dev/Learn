import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogLinearTest {
    @Test fun `small values get a bucket each`() {
        val h = LogLinear(bits = 2)
        assertEquals(listOf(0, 1, 2, 3), (0L..3L).map { h.index(it) })
    }

    @Test fun `each power of two is split into sub buckets`() {
        val h = LogLinear(bits = 2)
        assertEquals("4..7 are exact too", listOf(4, 5, 6, 7), (4L..7L).map { h.index(it) })
        assertEquals("8 and 9 share a bucket of width 2", listOf(8, 8, 9, 9), (8L..11L).map { h.index(it) })
        assertEquals("1000 lands in bucket 35", 35, h.index(1000))
        assertEquals("which starts at 896", 896L, h.lowerBound(h.index(1000)))
    }

    @Test fun `a bucket is never wider than 1 over sub of its values`() {
        val h = LogLinear(bits = 5)
        for (v in listOf(33L, 1_000L, 123_456L, 9_876_543_210L)) {
            val lo = h.lowerBound(h.index(v))
            assertTrue("$v is in [${lo}, ...)", lo <= v)
            assertTrue("$v is within 1/32 of $lo", (v - lo) * 32 < lo + 32)
        }
    }

    @Test fun `percentiles come from the bucket holding the rank`() {
        val h = LogLinear(bits = 2)
        for (v in 1L..100L) h.record(v)
        assertEquals("the 50th value is 50, in the bucket starting at 48", 48L, h.percentile(0.50))
        assertEquals("the 99th value is 99, in the bucket starting at 96", 96L, h.percentile(0.99))
        assertEquals("the 1st value is 1", 1L, h.percentile(0.01))
    }

    @Test fun `a long tail shows up in p99 but not in p50`() {
        val h = LogLinear(bits = 4)
        repeat(980) { h.record(20) }
        repeat(20) { h.record(5_000) }
        assertEquals(20L, h.percentile(0.50))
        assertTrue("p99 is in the slow group", h.percentile(0.99) > 4_500)
    }
}
