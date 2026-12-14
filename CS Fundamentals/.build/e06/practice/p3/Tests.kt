import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DecodeTest {
    private fun lits(s: String) = s.map { Lit(it) }

    @Test fun `literals are copied as they are`() {
        assertEquals("abc", decode(lits("abc")))
    }

    @Test fun `a match repeats earlier text`() {
        assertEquals("abcabc!", decode(lits("abc") + Match(3, 3) + Lit('!')))
    }

    @Test fun `the RFC's overlapping match`() {
        assertEquals("XYXYXYX", decode(lits("XY") + Match(5, 2)))
    }

    @Test fun `distance 1 is run-length encoding`() {
        assertEquals("a".repeat(10), decode(listOf(Lit('a'), Match(9, 1))))
    }

    @Test fun `a distance before the start is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { decode(lits("ab") + Match(2, 3)) }
        assertThrows(IllegalArgumentException::class.java) { decode(lits("ab") + Match(2, 0)) }
    }
}
