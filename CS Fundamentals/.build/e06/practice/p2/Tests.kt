import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CanonicalTest {
    @Test fun `the RFC's first example ABCD`() {
        assertEquals(listOf("10", "0", "110", "111"), canonicalCodes(intArrayOf(2, 1, 3, 3)))
    }

    @Test fun `the RFC's worked example A to H`() {
        assertEquals(listOf("010", "011", "100", "101", "110", "00", "1110", "1111"),
            canonicalCodes(intArrayOf(3, 3, 3, 3, 3, 2, 4, 4)))
    }

    @Test fun `equal lengths count up in symbol order`() {
        assertEquals(listOf("00", "01", "10", "11"), canonicalCodes(intArrayOf(2, 2, 2, 2)))
    }

    @Test fun `unused symbols get no code and use none up`() {
        assertEquals(listOf("", "0", "", "10", "11"), canonicalCodes(intArrayOf(0, 1, 0, 2, 2)))
    }

    @Test fun `no code is a prefix of another`() {
        val codes = canonicalCodes(intArrayOf(4, 1, 3, 2, 4))
        for (a in codes) for (b in codes)
            if (a !== b) assertFalse("$a is a prefix of $b in $codes", b.startsWith(a))
    }
}
