import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatUnitTest {
    @Test fun `the prefix function of ababaca`() {
        assertArrayEquals(intArrayOf(0, 0, 1, 2, 3, 0, 1), prefixFunction("ababaca"))
    }

    @Test fun `the prefix function falls back to shorter borders`() {
        assertArrayEquals("aabaaab", intArrayOf(0, 1, 0, 1, 2, 2, 3), prefixFunction("aabaaab"))
        assertArrayEquals("empty string", intArrayOf(), prefixFunction(""))
    }

    @Test fun `a string made of copies gives the copy`() {
        assertEquals("abc", repeatUnit("abcabcabc"))
        assertEquals("a", repeatUnit("aaaa"))
        assertEquals("abab is ab twice", "ab", repeatUnit("abababab"))
    }

    @Test fun `a period that doesn't divide the length is no unit`() {
        assertEquals("abcab has period 3, but 5 isn't a multiple of 3", "abcab", repeatUnit("abcab"))
        assertEquals("aabaa", repeatUnit("aabaa"))
    }

    @Test fun `short and empty strings`() {
        assertEquals("", repeatUnit(""))
        assertEquals("x", repeatUnit("x"))
        assertEquals("xy", repeatUnit("xy"))
    }
}
