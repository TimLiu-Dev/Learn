import org.junit.Assert.assertEquals
import org.junit.Test

class MinuteCounterTest {
    @Test fun `a window waits for the watermark`() {
        val c = MinuteCounter(delay = 10)
        assertEquals(emptyList<String>(), c.onEvent(5))
        assertEquals(emptyList<String>(), c.onEvent(50))
        assertEquals("watermark is 65 - 10 = 55: too early", emptyList<String>(), c.onEvent(65))
        assertEquals("watermark is 70 - 10 = 60: fire [0, 60)", listOf("0=2"), c.onEvent(70))
    }

    @Test fun `an out-of-order event within the delay still counts`() {
        val c = MinuteCounter(delay = 10)
        c.onEvent(5); c.onEvent(65)
        c.onEvent(58)                                    // 7 s out of order, watermark only 55
        assertEquals(listOf("0=2"), c.onEvent(71))
        assertEquals(0, c.dropped)
    }

    @Test fun `an event behind a fired window is dropped`() {
        val c = MinuteCounter(delay = 10)
        c.onEvent(5); c.onEvent(70)
        assertEquals(emptyList<String>(), c.onEvent(30))
        assertEquals(1, c.dropped)
        assertEquals(listOf("60=1"), c.finish())
    }

    @Test fun `one event can fire several windows, oldest first`() {
        val c = MinuteCounter(delay = 100)
        c.onEvent(70); c.onEvent(10)
        assertEquals("watermark 230 - 100 = 130", listOf("0=1", "60=1"), c.onEvent(230))
        assertEquals(listOf("180=1"), c.finish())
    }

    @Test fun `finish fires everything that is left`() {
        val c = MinuteCounter(delay = 100)
        c.onEvent(10); c.onEvent(70); c.onEvent(130)
        assertEquals(listOf("0=1", "60=1", "120=1"), c.finish())
    }
}
