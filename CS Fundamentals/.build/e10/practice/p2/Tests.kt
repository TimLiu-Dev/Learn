import org.junit.Assert.assertEquals
import org.junit.Test

class BpeTest {
    private fun w(s: String) = s.split(" ")

    @Test fun `pairs are weighted by word frequency`() {
        val counts = countPairs(mapOf(w("l o w </w>") to 5, w("l o w e r </w>") to 2))
        assertEquals("(l, o)", 7, counts["l" to "o"])
        assertEquals("(w, </w>)", 5, counts["w" to "</w>"])
        assertEquals("(e, r)", 2, counts["e" to "r"])
        assertEquals("number of distinct pairs", 6, counts.size)
    }

    @Test fun `merge joins every occurrence`() {
        assertEquals(w("lo w lo w </w>"), merge(w("l o w l o w </w>"), "l" to "o"))
    }

    @Test fun `merge scans left to right without overlaps`() {
        assertEquals(w("aa a </w>"), merge(w("a a a </w>"), "a" to "a"))
    }

    @Test fun `the paper's example learns es, est, est end-of-word`() {
        val merges = learn(linkedMapOf("low" to 5, "lower" to 2, "newest" to 6, "widest" to 3), 4)
        assertEquals(listOf("e" to "s", "es" to "t", "est" to "</w>", "l" to "o"), merges)
    }
}
