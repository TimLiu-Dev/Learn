import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StripedCounterTest {
    @Test fun `a new counter sums to zero`() {
        assertEquals(0L, StripedCounter(4).sum())
    }

    @Test fun `stripes sit PAD slots apart`() {
        val c = StripedCounter(4)
        assertEquals(listOf(0, 16, 32, 48, 0), (0..4).map { c.cellIndex(it) })
    }

    @Test fun `a negative hint still picks a valid cell`() {
        val c = StripedCounter(4)
        val i = c.cellIndex(-7)
        assertTrue("index $i must be one of 0, 16, 32, 48", i in listOf(0, 16, 32, 48))
        c.increment(-7)
        assertEquals(1L, c.sum())
    }

    @Test fun `two threads with different hints add up exactly`() {
        val c = StripedCounter(8)
        val threads = List(2) { t -> Thread { repeat(50_000) { c.increment(t * 31 - 5) } } }
        threads.forEach { it.start() }; threads.forEach { it.join() }
        assertEquals(100_000L, c.sum())
    }
}
