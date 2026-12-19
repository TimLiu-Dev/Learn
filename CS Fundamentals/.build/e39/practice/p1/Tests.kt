import org.junit.Assert.assertEquals
import org.junit.Test

class RecoverTest {
    @Test fun `a committed write that never reached the disk is redone`() {
        val log = listOf(Update(1, "a", 0, 10), Commit(1))
        assertEquals(mapOf("a" to 10), recover(mapOf("a" to 0), log))
    }

    @Test fun `a stolen page from a loser is undone`() {
        val log = listOf(Update(2, "b", 0, 20))
        assertEquals(mapOf("b" to 0), recover(mapOf("b" to 20), log))
    }

    @Test fun `a loser that wrote one key twice goes back to the very first value`() {
        val log = listOf(Update(2, "a", 0, 1), Update(2, "a", 1, 2))
        assertEquals("undo must run newest first", mapOf("a" to 0), recover(mapOf("a" to 2), log))
    }

    @Test fun `winners and losers in one log`() {
        val log = listOf(Update(1, "a", 0, 10), Update(2, "b", 0, 20), Commit(1), Update(2, "a", 10, 15), Update(3, "c", 0, 30), Commit(3))
        val disk = mapOf("a" to 15, "b" to 0, "c" to 0)
        assertEquals(mapOf("a" to 10, "b" to 0, "c" to 30), recover(disk, log))
    }

    @Test fun `recovering twice gives the same answer, and the input is untouched`() {
        val log = listOf(Update(1, "a", 0, 10), Commit(1), Update(2, "a", 10, 11))
        val disk = mapOf("a" to 11)
        val once = recover(disk, log)
        assertEquals(once, recover(once, log))
        assertEquals("don't modify the caller's map", mapOf("a" to 11), disk)
    }
}
