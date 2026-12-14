import org.junit.Assert.assertEquals
import org.junit.Test

class InvertedIndexTest {
    private val docs = listOf(
        "A secret society summons a dragon to take over the city.",
        "A hobbit and thirteen dwarves face a dragon.",
        "Dragon, dragon, DRAGON! A small city panics.",
        "How to grow snapdragons in a small garden.",
    )
    private val index = buildIndex(docs)

    @Test fun `postings are 1-based, ascending, one id per document`() {
        assertEquals("dragon", listOf(1, 2, 3), index["dragon"])
        assertEquals("city", listOf(1, 3), index["city"])
        assertEquals("a", listOf(1, 2, 3, 4), index["a"])
    }

    @Test fun `words are tokens, not substrings`() {
        assertEquals("snapdragons is its own term", listOf(4), index["snapdragons"])
        assertEquals("no term 'snap'", null, index["snap"])
    }

    @Test fun `intersect keeps ids in both lists, in order`() {
        assertEquals(listOf(3, 7), intersect(listOf(1, 3, 5, 7), listOf(2, 3, 4, 7, 9)))
        assertEquals("one empty", emptyList<Int>(), intersect(emptyList(), listOf(1, 2)))
        assertEquals("different lengths", listOf(9), intersect(listOf(9), listOf(1, 2, 3, 4, 5, 6, 7, 8, 9)))
    }

    @Test fun `search needs every word, in any case`() {
        assertEquals("dragon city", listOf(1, 3), search(index, "dragon city"))
        assertEquals("SMALL City dragon", listOf(3), search(index, "SMALL City dragon"))
    }

    @Test fun `an unknown word or an empty query finds nothing`() {
        assertEquals("unknown", emptyList<Int>(), search(index, "dragon wizard"))
        assertEquals("empty", emptyList<Int>(), search(index, "  ...  "))
    }
}
