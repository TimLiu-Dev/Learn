import org.junit.Assert.*
import org.junit.Test

class GshareTest {
    private fun accuracy(p: Gshare, pc: Int, outcomes: List<Boolean>): Int {
        var right = 0
        for (t in outcomes) { if (p.predict(pc) == t) right++; p.update(pc, t) }
        return right
    }

    @Test fun `a 2-bit counter saturates at 0 and 3`() {
        val c = Counter2()
        repeat(5) { c.update(true) }
        assertEquals(3, c.value)
        c.update(false)
        assertTrue("one not-taken doesn't flip a strong taken", c.predict())
        repeat(5) { c.update(false) }
        assertEquals(0, c.value)
        assertFalse(c.predict())
    }

    @Test fun `history keeps only the low bits`() {
        val g = Gshare(3)
        listOf(true, true, false, true, true).forEach { g.update(5, it) }
        assertEquals("last three outcomes: 0, 1, 1", 0b011, g.history)
    }

    @Test fun `an alternating branch is learned`() {
        val g = Gshare(4)
        val pattern = List(200) { it % 2 == 0 }
        accuracy(g, 12, pattern)                           // warm up
        assertEquals("all 200 right once warmed up", 200, accuracy(g, 12, pattern))
    }

    @Test fun `a loop that runs 4 times is learned, exit included`() {
        val g = Gshare(6)
        val loop = List(100) { listOf(true, true, true, true, false) }.flatten()
        accuracy(g, 40, loop)
        assertEquals(500, accuracy(g, 40, loop))
    }
}
