import org.junit.Assert.assertEquals
import org.junit.Test

class DeltaTest {
    @Test fun `the delta of an increment holds only the new entry`() {
        assertEquals(mapOf("A" to 4L), incrementDelta(mapOf("A" to 3L, "B" to 9L), "A"))
        assertEquals(mapOf("C" to 1L), incrementDelta(mapOf("A" to 3L), "C"))
    }

    @Test fun `applying your own delta is the same as incrementing`() {
        val s = mapOf("A" to 3L, "B" to 9L)
        assertEquals(mapOf("A" to 4L, "B" to 9L), merge(s, incrementDelta(s, "A")))
    }

    @Test fun `deltas that arrive out of order and twice still converge`() {
        var a: GCounter = emptyMap()
        val deltas = mutableListOf<GCounter>()
        repeat(3) { val d = incrementDelta(a, "A"); a = merge(a, d); deltas += d }
        var b: GCounter = emptyMap()
        for (d in listOf(deltas[2], deltas[0], deltas[2], deltas[1])) b = merge(b, d)
        assertEquals("B must reach A's state, 3", a, b)
    }

    @Test fun `deltaSince sends only what the peer has not acknowledged`() {
        val state = mapOf("A" to 5L, "B" to 2L, "C" to 7L)
        assertEquals(mapOf("A" to 5L, "C" to 7L), deltaSince(state, mapOf("A" to 3L, "B" to 2L)))
        assertEquals(emptyMap<String, Long>(), deltaSince(state, state))
    }

    @Test fun `catching up with a delta equals merging the whole state`() {
        val mine = mapOf("A" to 5L, "B" to 2L)
        val peer = mapOf("A" to 3L, "B" to 2L, "C" to 1L)
        assertEquals(merge(peer, mine), merge(peer, deltaSince(mine, peer)))
    }
}
