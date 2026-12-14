import org.junit.Assert.assertEquals
import org.junit.Test

class CommitTest {
    @Test fun `five servers - the highest index on three of them commits`() {
        assertEquals(4, advanceCommit(intArrayOf(5, 4, 4, 2, 1), listOf(3, 3, 3, 3, 3), currentTerm = 3, commitIndex = 1))
    }

    @Test fun `figure 8 (c) - an old-term entry on a majority is not committed`() {
        assertEquals("index 2 is from term 2, the leader is in term 4",
            1, advanceCommit(intArrayOf(3, 2, 2, 1, 1), listOf(1, 2, 4), currentTerm = 4, commitIndex = 1))
    }

    @Test fun `figure 8 (e) - a current-term entry on a majority commits everything before it too`() {
        assertEquals(3, advanceCommit(intArrayOf(3, 3, 3, 1, 1), listOf(1, 2, 4), currentTerm = 4, commitIndex = 1))
    }

    @Test fun `four servers need three copies`() {
        assertEquals("only 7 and 9 hold index 7; 5, 7 and 9 hold index 5",
            5, advanceCommit(intArrayOf(7, 5, 3, 9), List(9) { 2 }, currentTerm = 2, commitIndex = 0))
    }

    @Test fun `the commit index never goes backwards`() {
        assertEquals(6, advanceCommit(intArrayOf(6, 3, 3, 0, 0), List(6) { 1 }, currentTerm = 1, commitIndex = 6))
    }
}
