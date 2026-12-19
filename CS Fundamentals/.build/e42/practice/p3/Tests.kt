import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShorTest {
    @Test fun `the period of 7 mod 15 is 4`() {
        assertEquals(4, period(7, 15))
    }

    @Test fun `the period of 2 mod 21 is 6`() {
        assertEquals("2, 4, 8, 16, 11, 1", 6, period(2, 21))
    }

    @Test fun `a good period gives the factors`() {
        assertEquals("15 from a = 7, r = 4", Pair(3, 5), factorFromPeriod(7, 4, 15))
        assertEquals("21 from a = 2, r = 6", Pair(3, 7), factorFromPeriod(2, 6, 21))
        assertEquals("15 from a = 4, r = 2", Pair(3, 5), factorFromPeriod(4, 2, 15))
    }

    @Test fun `an odd period is no use`() {
        assertEquals("4^3 = 64 = 1 mod 21", 3, period(4, 21))
        assertNull(factorFromPeriod(4, 3, 21))
    }

    @Test fun `a square root of 1 that is -1 is no use`() {
        assertEquals("14^2 = 196 = 1 mod 15", 2, period(14, 15))
        assertNull("14 = -1 mod 15", factorFromPeriod(14, 2, 15))
    }
}
