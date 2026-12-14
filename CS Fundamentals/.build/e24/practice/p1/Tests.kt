import org.junit.Assert.assertEquals
import org.junit.Test

class AppendTest {
    private fun e(term: Int, cmd: String) = Entry(term, cmd)

    @Test fun `an empty follower takes the first entries`() {
        val f = Follower(term = 1)
        assertEquals(Reply(1, true, 2), f.receive(Append(1, 0, 0, listOf(e(1, "a"), e(1, "b")), 0)))
        assertEquals(listOf(e(1, "a"), e(1, "b")), f.log)
    }

    @Test fun `a missing or mismatched prevIndex is refused and the log is untouched`() {
        val f = Follower(2, mutableListOf(e(1, "a"), e(1, "b")))
        assertEquals("prevIndex 3 doesn't exist", Reply(2, false, 0), f.receive(Append(2, 3, 2, listOf(e(2, "d")), 0)))
        assertEquals("index 2 has term 1, not 2", Reply(2, false, 0), f.receive(Append(2, 2, 2, listOf(e(2, "d")), 0)))
        assertEquals(listOf(e(1, "a"), e(1, "b")), f.log)
    }

    @Test fun `a stale term is refused and a newer one is adopted`() {
        val f = Follower(5, mutableListOf(e(1, "a")))
        assertEquals(Reply(5, false, 0), f.receive(Append(4, 1, 1, listOf(e(4, "x")), 1)))
        assertEquals(Reply(7, true, 1), f.receive(Append(7, 1, 1, emptyList(), 0)))
        assertEquals(7, f.term)
    }

    @Test fun `a conflicting entry is deleted with everything after it`() {
        val f = Follower(3, mutableListOf(e(1, "a"), e(2, "b"), e(2, "c"), e(2, "d")))
        assertEquals(Reply(3, true, 2), f.receive(Append(3, 1, 1, listOf(e(3, "B")), 0)))
        assertEquals(listOf(e(1, "a"), e(3, "B")), f.log)
    }

    @Test fun `a late, shorter AppendEntries does not erase entries that are already there`() {
        val f = Follower(1)
        f.receive(Append(1, 0, 0, listOf(e(1, "a"), e(1, "b"), e(1, "c")), 0))
        val reply = f.receive(Append(1, 0, 0, listOf(e(1, "a")), 0))          // sent earlier, delivered later
        assertEquals(Reply(1, true, 1), reply)
        assertEquals("the reordered message must not cut b and c", listOf(e(1, "a"), e(1, "b"), e(1, "c")), f.log)
    }

    @Test fun `commitIndex is min of leaderCommit and the last new index, and never goes back`() {
        val f = Follower(1)
        f.receive(Append(1, 0, 0, listOf(e(1, "a"), e(1, "b"), e(1, "c")), 5))
        assertEquals("only 3 entries are known to match", 3, f.commitIndex)
        f.receive(Append(1, 1, 1, emptyList(), 9))                              // a late heartbeat from nextIndex 2
        assertEquals("a late heartbeat can't un-commit", 3, f.commitIndex)
    }
}
