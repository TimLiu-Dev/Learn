import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Bm25Test {
    @Test fun `a word in an average-length fable scores as worked out by hand`() {
        // idf = ln(1 + 287.5 / 26.5) = 2.4722; B = 1; 2.4722 × 2 / (1.2 + 2) = 1.5452
        assertEquals(1.5452, bm25(tf = 2, df = 26, docs = 313, length = 80, avgLength = 80.0), 1e-4)
    }

    @Test fun `repeating a word saturates below the idf`() {
        val idf = bm25(tf = 1_000_000, df = 26, docs = 313, length = 80, avgLength = 80.0)
        assertTrue("got $idf", idf < 2.4723 && idf > 2.47)
        assertTrue(bm25(2, 26, 313, 80, 80.0) - bm25(1, 26, 313, 80, 80.0) > bm25(9, 26, 313, 80, 80.0) - bm25(8, 26, 313, 80, 80.0))
    }

    @Test fun `the same tf counts for less in a longer document`() {
        val short = bm25(3, 26, 313, 40, 80.0)
        val long = bm25(3, 26, 313, 160, 80.0)
        assertTrue("short $short should beat long $long", short > long)
        assertEquals("b = 0 ignores length", bm25(3, 26, 313, 40, 80.0, b = 0.0), bm25(3, 26, 313, 160, 80.0, b = 0.0), 1e-12)
    }

    @Test fun `the perfect ranking has nDCG 1`() {
        assertEquals(1.0, ndcg(listOf(2, 1, 0, 0), listOf(1, 2), 10), 1e-9)
    }

    @Test fun `the one relevant fable at rank 2 gives 1 over log2 of 3`() {
        assertEquals(0.6309, ndcg(listOf(0, 2, 0), listOf(2), 10), 1e-4)
    }

    @Test fun `only the first k ranks count, and no relevant fable gives 0`() {
        assertEquals(0.0, ndcg(listOf(0, 0, 2), listOf(2), 2), 1e-9)
        assertEquals(0.0, ndcg(listOf(0, 0), emptyList(), 10), 1e-9)
    }
}
