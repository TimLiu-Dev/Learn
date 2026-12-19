import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModTest {
    @Test fun `the RSA textbook inverse`() {
        assertEquals(2753L, inverse(17, 3120))
    }

    @Test fun `the inverse is always in 0 until m`() {
        assertEquals("3 * 5 = 15 = 1 (mod 7)", 5L, inverse(3, 7))
        assertEquals("2 * 6 = 12 = 1 (mod 11)", 6L, inverse(2, 11))
    }

    @Test fun `no inverse when gcd is not 1`() {
        assertNull("gcd(6, 9) = 3", inverse(6, 9))
    }

    @Test fun `inverse agrees with BigInteger on many inputs`() {
        val m = 1_000_003L
        for (a in 1L..2000L) {
            val want = BigInteger.valueOf(a).modInverse(BigInteger.valueOf(m)).toLong()
            assertEquals("inverse($a, $m)", want, inverse(a, m))
        }
    }

    @Test fun `powMod agrees with BigInteger, including huge exponents`() {
        val m = 2_147_483_647L
        for (e in listOf(0L, 1L, 2L, 65537L, Long.MAX_VALUE)) {
            val want = BigInteger.valueOf(3).modPow(BigInteger.valueOf(e), BigInteger.valueOf(m)).toLong()
            assertEquals("3^$e mod $m", want, powMod(3, e, m))
        }
    }
}
