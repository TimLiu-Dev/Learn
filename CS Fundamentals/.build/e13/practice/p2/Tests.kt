import org.junit.Assert.assertEquals
import org.junit.Test

class RenoTest {
    @Test fun `slow start doubles below ssthresh`() {
        assertEquals(Cc(8, 64), step(Cc(4, 64), Signal.ACKED_ALL))
    }

    @Test fun `slow start stops at ssthresh instead of overshooting`() {
        assertEquals(Cc(12, 12), step(Cc(8, 12), Signal.ACKED_ALL))
    }

    @Test fun `congestion avoidance adds one segment per round trip`() {
        assertEquals(Cc(13, 12), step(Cc(12, 12), Signal.ACKED_ALL))
    }

    @Test fun `three duplicate ACKs halve the window`() {
        assertEquals(Cc(10, 10), step(Cc(20, 64), Signal.DUP_ACKS))
        assertEquals("ssthresh never goes below 2", Cc(2, 2), step(Cc(3, 64), Signal.DUP_ACKS))
    }

    @Test fun `a timeout restarts from one segment`() {
        assertEquals(Cc(1, 10), step(Cc(20, 64), Signal.TIMEOUT))
    }

    @Test fun `trace shows the sawtooth`() {
        val a = Signal.ACKED_ALL
        assertEquals(listOf(2, 4, 8, 4, 5, 6, 1, 2, 3, 4),
            trace(listOf(a, a, a, Signal.DUP_ACKS, a, a, Signal.TIMEOUT, a, a, a)))
    }
}
