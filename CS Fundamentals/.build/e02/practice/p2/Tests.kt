import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class HorspoolTest {
    @Test fun `finds a word in a sentence`() {
        assertEquals(4, horspool("the cheshire cat", "cheshire"))
        assertEquals(13, horspool("the cheshire cat", "cat"))
    }

    @Test fun `not found, too long and empty`() {
        assertEquals(-1, horspool("rabbit", "hole"))
        assertEquals("pattern longer than text", -1, horspool("ab", "abc"))
        assertEquals("empty pattern", 0, horspool("abc", ""))
    }

    @Test fun `a repeated char uses its last position in the pattern`() {
        assertEquals("abcab in xabcab", 1, horspool("xabcab", "abcab"))
        assertEquals(1, horspool("aabab", "abab"))
    }

    @Test fun `chars outside Latin-1 work`() {
        assertEquals(4, horspool("so “mad” here", "mad"))
        assertEquals(2, horspool("a—“b”", "“b”"))
    }

    @Test fun `agrees with indexOf on 3000 random cases`() {
        val rnd = Random(7)
        repeat(3000) {
            val text = String(CharArray(rnd.nextInt(0, 30)) { "abc"[rnd.nextInt(3)] })
            val pat = String(CharArray(rnd.nextInt(1, 5)) { "abc"[rnd.nextInt(3)] })
            assertEquals("text=$text pat=$pat", text.indexOf(pat), horspool(text, pat))
        }
    }
}
