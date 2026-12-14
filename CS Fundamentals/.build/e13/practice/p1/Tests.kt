import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiverTest {
    @Test fun `in-order segments move the ACK and shrink the window`() {
        val r = Receiver(10)
        assertEquals(Ack(3, 7), r.onSegment(0, "hel"))
        assertEquals(Ack(5, 5), r.onSegment(3, "lo"))
        assertEquals("hello", r.read(10))
    }

    @Test fun `a segment after a gap is held, and the ACK repeats`() {
        val r = Receiver(10)
        r.onSegment(0, "ab")
        assertEquals("duplicate ACK: still waiting for byte 2", Ack(2, 8), r.onSegment(4, "ef"))
        assertEquals("held bytes are not readable yet", "ab", r.read(10))
    }

    @Test fun `filling the gap jumps the cumulative ACK past the held data`() {
        val r = Receiver(10)
        r.onSegment(0, "ab")
        r.onSegment(4, "ef")
        assertEquals(Ack(6, 4), r.onSegment(2, "cd"))
        assertEquals("abcdef", r.read(10))
    }

    @Test fun `a retransmitted duplicate is ignored`() {
        val r = Receiver(10)
        r.onSegment(0, "ab")
        assertEquals(Ack(2, 8), r.onSegment(0, "ab"))
        assertEquals("ab", r.read(10))
    }

    @Test fun `a full buffer advertises zero, and reading reopens the window`() {
        val r = Receiver(4)
        assertEquals(Ack(4, 0), r.onSegment(0, "abcd"))
        assertEquals("ab", r.read(2))
        assertEquals("an empty window probe gets the new window", Ack(4, 2), r.onSegment(4, ""))
    }
}
