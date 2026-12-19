import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisTest {
    // The checkpoint saw T1 (last 3) and T2 (last 2); P0 dirty since 1, P1 dirty since 2.
    private val ck = CkEnd(5, mapOf(1 to 3, 2 to 2), mapOf(0 to 1, 1 to 2))

    @Test fun `the checkpoint's tables are the starting point`() {
        assertEquals(Tables(mapOf(1 to 3, 2 to 2), mapOf(0 to 1, 1 to 2), emptySet()), analysis(listOf(ck)))
    }

    @Test fun `END removes a transaction, COMMIT without END stays and is marked`() {
        val t = analysis(listOf(ck, Commit(6, 1), End(7, 1), Commit(8, 2)))
        assertEquals(mapOf(2 to 8), t.att)
        assertEquals(setOf(2), t.committed)
    }

    @Test fun `a new transaction and a new dirty page are added`() {
        val t = analysis(listOf(CkEnd(5, emptyMap(), emptyMap()), Update(6, 3, 2), Update(7, 3, 2)))
        assertEquals(mapOf(3 to 7), t.att)
        assertEquals("recLSN is the FIRST record that dirtied P2", mapOf(2 to 6), t.dpt)
    }

    @Test fun `a page already in the DPT keeps its older recLSN`() {
        val t = analysis(listOf(ck, Update(6, 2, 1)))
        assertEquals(mapOf(0 to 1, 1 to 2), t.dpt)
    }

    @Test fun `the three redo tests`() {
        val dpt = mapOf(1 to 20)
        assertFalse("P2 is not dirty", shouldRedo(31, 2, dpt, 0))
        assertFalse("10 is older than recLSN 20", shouldRedo(10, 1, dpt, 0))
        assertFalse("the page on disk already has 22", shouldRedo(22, 1, dpt, 25))
        assertTrue("30 is newer than pageLSN 25", shouldRedo(30, 1, dpt, 25))
        assertTrue("LSN equal to recLSN counts", shouldRedo(20, 1, dpt, 0))
    }
}
