import org.junit.Assert.assertEquals
import org.junit.Test

class AbortTest {
    // T1 and T2 interleaved: T1 wrote a twice and b once, T2 wrote c.
    private fun log() = mutableListOf<Rec>(
        Update(1, 1, 0, "a", 0, 5), Update(2, 2, 0, "c", 0, 7), Update(3, 1, 1, "a", 5, 6), Update(4, 1, 3, "b", 0, 9))
    private fun data() = mutableMapOf("a" to 6, "b" to 9, "c" to 7)

    @Test fun `abort appends ABORT, one CLR per update, then END`() {
        val log = log(); abort(log, data(), 1)
        assertEquals(listOf("Abort", "Clr", "Clr", "Clr", "End"), log.drop(4).map { it::class.simpleName })
        assertEquals("LSNs are positions", listOf(5, 6, 7, 8, 9), log.drop(4).map { it.lsn })
    }

    @Test fun `CLRs undo newest first and restore before images`() {
        val log = log(); val data = data(); abort(log, data, 1)
        assertEquals(listOf("b" to 0, "a" to 5, "a" to 0), log.filterIsInstance<Clr>().map { it.key to it.value })
        assertEquals("T2's c is untouched", mapOf("a" to 0, "b" to 0, "c" to 7), data)
    }

    @Test fun `undoNext points at the next update still to undo`() {
        val log = log(); abort(log, data(), 1)
        assertEquals("CLR for 4 -> 3, for 3 -> 1, for 1 -> 0", listOf(3, 1, 0), log.filterIsInstance<Clr>().map { it.undoNext })
    }

    @Test fun `prev chains the transaction's own records`() {
        val log = log(); abort(log, data(), 1)
        assertEquals("ABORT follows 4, then each record follows the last", listOf(4, 5, 6, 7, 8), log.drop(4).map { it.prev })
    }

    @Test fun `aborting T2 skips T1's records`() {
        val log = log(); val data = data(); abort(log, data, 2)
        assertEquals(listOf(2, 5, 6), log.drop(4).map { it.prev })
        assertEquals("T1's a is untouched", 6, data["a"])
        assertEquals(0, data["c"])
    }
}
