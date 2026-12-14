import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTest {
    @Test fun `OSTEP chapter 22 stream with three frames`() {
        assertEquals(7, clockFaults(listOf(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1), 3))
    }

    @Test fun `a recently used page gets a second chance`() {
        // After 4 evicts 1, page 2 is used again, so 5 must evict 3, and the last 2 is a hit.
        // FIFO would evict 2 instead and fault 6 times.
        assertEquals(5, clockFaults(listOf(1, 2, 3, 4, 2, 5, 2), 3))
    }

    @Test fun `with room for every page only cold misses fault`() {
        assertEquals(3, clockFaults(listOf(1, 2, 1, 2, 3, 3, 1), 5))
    }

    @Test fun `clock is not immune to Belady's anomaly`() {
        val belady = listOf(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5)
        assertEquals("3 frames", 9, clockFaults(belady, 3))
        assertEquals("4 frames", 10, clockFaults(belady, 4))
    }

    @Test fun `one frame faults on every change of page`() {
        assertEquals(4, clockFaults(listOf(7, 7, 8, 7, 7, 9), 1))
    }
}
