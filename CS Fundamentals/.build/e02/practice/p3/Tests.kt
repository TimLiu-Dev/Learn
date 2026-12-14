import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class SuffixQueryTest {
    private fun countOf(s: String, pat: String) = count(s, suffixArray(s), pat)

    @Test fun `counts every occurrence, overlaps included`() {
        assertEquals(2, countOf("banana", "ana"))
        assertEquals(3, countOf("banana", "a"))
        assertEquals("aa in aaaa", 3, countOf("aaaa", "aa"))
    }

    @Test fun `absent and too-long patterns count 0`() {
        assertEquals(0, countOf("banana", "nab"))
        assertEquals(0, countOf("banana", "bananas"))
        assertEquals(0, countOf("", "a"))
    }

    @Test fun `agrees with an indexOf loop on random strings`() {
        val rnd = Random(3)
        repeat(500) {
            val s = String(CharArray(rnd.nextInt(0, 25)) { "ab"[rnd.nextInt(2)] })
            val pat = String(CharArray(rnd.nextInt(1, 4)) { "ab"[rnd.nextInt(2)] })
            val expected = s.indices.count { s.startsWith(pat, it) }
            assertEquals("s=$s pat=$pat", expected, countOf(s, pat))
        }
    }

    @Test fun `longest repeated substring`() {
        assertEquals("ana", longestRepeated("banana", suffixArray("banana")))
        assertEquals("overlaps allowed", "aaa", longestRepeated("aaaa", suffixArray("aaaa")))
        assertEquals("abcd", longestRepeated("abcdxabcdy", suffixArray("abcdxabcdy")))
    }

    @Test fun `nothing repeats`() {
        assertEquals("", longestRepeated("abc", suffixArray("abc")))
        assertEquals("", longestRepeated("", suffixArray("")))
    }
}
