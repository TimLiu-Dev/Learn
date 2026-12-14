import org.junit.Assert.assertEquals
import org.junit.Test

class PhraseTest {
    // 1: "the fox and the grapes: the grapes are sour"   2: "sour grapes, said the fox"
    // 3: "the lion and the mouse"                        4: "a lion caught a mouse"
    private val index: PositionalIndex = mapOf(
        "fox" to mapOf(1 to listOf(1), 2 to listOf(4)),
        "grapes" to mapOf(1 to listOf(4, 6), 2 to listOf(1)),
        "sour" to mapOf(1 to listOf(8), 2 to listOf(0)),
        "said" to mapOf(2 to listOf(2)),
        "lion" to mapOf(3 to listOf(1), 4 to listOf(1)),
        "mouse" to mapOf(3 to listOf(4), 4 to listOf(4)),
        "caught" to mapOf(4 to listOf(2)),
    )

    @Test fun `a two-word phrase must be adjacent and in order`() {
        assertEquals(listOf(2), phrase(index, listOf("sour" to 0, "grapes" to 1)))
    }

    @Test fun `order matters even when both words are there`() {
        assertEquals(emptyList<Int>(), phrase(index, listOf("grapes" to 0, "sour" to 1)))
    }

    @Test fun `stop word gaps in the query must match the gaps in the text`() {
        // "grapes are sour": grapes at 0, sour at 2 ("are" was a stop word)
        assertEquals(listOf(1), phrase(index, listOf("grapes" to 0, "sour" to 2)))
    }

    @Test fun `the offsets are relative to the first term, wherever it starts`() {
        // "the lion and the mouse": lion at 1, mouse at 4. Doc 4 has the same gap by accident.
        assertEquals(listOf(3, 4), phrase(index, listOf("lion" to 1, "mouse" to 4)))
    }

    @Test fun `a missing term means no match`() {
        assertEquals(emptyList<Int>(), phrase(index, listOf("lion" to 0, "tiger" to 1)))
    }

    @Test fun `near works in either order within the slop`() {
        assertEquals(listOf(2), near(index, "fox", "sour", 4))
        assertEquals(listOf(1, 2), near(index, "fox", "grapes", 3))
        assertEquals(emptyList<Int>(), near(index, "fox", "grapes", 2))
    }
}
