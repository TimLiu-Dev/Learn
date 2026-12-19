import org.junit.Assert.assertEquals
import org.junit.Test

class LivenessTest {
    @Test fun `straight-line code`() {
        // x = a + b; y = x * 2; return y
        val b = Blk("B", listOf(Instr("x", listOf("a", "b")), Instr("y", listOf("x")), Instr(null, listOf("y"))), emptyList())
        assertEquals(setOf("a", "b"), liveIn(listOf(b))["B"])
    }

    @Test fun `a variable that is overwritten before it is read is not live`() {
        val b = Blk("B", listOf(Instr("x", listOf("n")), Instr(null, listOf("x"))), emptyList())
        assertEquals(setOf("n"), liveIn(listOf(b))["B"])
    }

    @Test fun `both arms of an if feed the block before it`() {
        val blocks = listOf(
            Blk("entry", listOf(Instr("c", listOf("p"))), listOf("then", "else")),
            Blk("then", listOf(Instr(null, listOf("a"))), emptyList()),
            Blk("else", listOf(Instr(null, listOf("b"))), emptyList()),
        )
        assertEquals(setOf("p", "a", "b"), liveIn(blocks)["entry"])
    }

    @Test fun `a loop keeps its variables live round the back edge`() {
        // the gcd loop: head: c = b != 0; body: t = b; b = a % b; a = t; exit: return a
        val blocks = listOf(
            Blk("entry", emptyList(), listOf("head")),
            Blk("exit", listOf(Instr(null, listOf("a"))), emptyList()),
            Blk("head", listOf(Instr("c", listOf("b")), Instr(null, listOf("c"))), listOf("body", "exit")),
            Blk("body", listOf(Instr("t", listOf("b")), Instr("b", listOf("a", "b")), Instr("a", listOf("t"))), listOf("head")),
        )
        val live = liveIn(blocks)
        assertEquals("entry", setOf("a", "b"), live["entry"])
        assertEquals("head", setOf("a", "b"), live["head"])
        assertEquals("body", setOf("a", "b"), live["body"])
        assertEquals("exit", setOf("a"), live["exit"])
    }
}
