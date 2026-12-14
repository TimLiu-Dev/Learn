import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolcanoTest {
    @Test fun `filter keeps only the rows that pass`() {
        assertEquals(listOf(2, 4, 6), collect(Filter(ListScan((1..6).toList())) { it % 2 == 0 }))
    }

    @Test fun `filter with no matches gives no rows`() {
        assertEquals(emptyList<Int>(), collect(Filter(ListScan(listOf(1, 3, 5))) { it > 10 }))
    }

    @Test fun `limit returns the first n rows`() {
        assertEquals(listOf(1, 2, 3), collect(Limit(ListScan((1..10).toList()), 3)))
        assertEquals("LIMIT larger than the input", listOf(1, 2), collect(Limit(ListScan(listOf(1, 2)), 5)))
    }

    @Test fun `limit stops pulling once it has enough`() {
        val scan = ListScan((1..100).toList())
        assertEquals(listOf(2, 4), collect(Limit(Filter(scan) { it % 2 == 0 }, 2)))
        assertEquals("rows the scan had to produce for LIMIT 2 over evens", 4, scan.pulled)
    }

    @Test fun `limit 0 does no work at all`() {
        val scan = ListScan((1..100).toList())
        assertEquals(emptyList<Int>(), collect(Limit(scan, 0)))
        assertEquals("rows pulled for LIMIT 0", 0, scan.pulled)
    }

    @Test fun `a plan can be run twice and close reaches the scan`() {
        val scan = ListScan((1..10).toList())
        val plan = Limit(Filter(scan) { it > 5 }, 2)
        assertEquals(listOf(6, 7), collect(plan))
        assertEquals("second run after open()", listOf(6, 7), collect(plan))
        assertTrue("close() should reach the scan", scan.closed)
    }
}
