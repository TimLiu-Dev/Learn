import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DieHardTest {
    private val start = Jugs(0, 0)

    @Test fun `four gallons takes six moves`() {
        val trace = shortestTrace(start, ::jugMoves) { it.big == 4 }
        assertEquals("states from start to goal, so 7 states for 6 moves: $trace", 7, trace?.size)
    }

    @Test fun `the trace starts at the start, ends at a goal, and every step is a legal move`() {
        val trace = shortestTrace(start, ::jugMoves) { it.big == 4 }!!
        assertEquals(start, trace.first())
        assertEquals(4, trace.last().big)
        for ((a, b) in trace.zipWithNext()) assertTrue("$a -> $b is not one move", b in jugMoves(a))
    }

    @Test fun `a start that is already a goal is a one-state trace`() {
        assertEquals(listOf(start), shortestTrace(start, ::jugMoves) { it.small == 0 })
    }

    @Test fun `an unreachable goal gives null`() {
        assertNull(shortestTrace(start, ::jugMoves) { it.big == 6 })
    }

    @Test fun `it works on any state type`() {
        val trace = shortestTrace(1, { n -> listOf(n * 2, n + 1) }) { it == 10 }
        assertEquals(listOf(1, 2, 4, 5, 10), trace)
    }
}
