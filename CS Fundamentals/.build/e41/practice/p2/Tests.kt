import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Test

class RsaTest {
    private fun b(x: Long) = BigInteger.valueOf(x)
    private val e = b(17)

    @Test fun `the textbook key`() {
        assertEquals(Key(b(3233), b(2753)), keyFrom(b(61), b(53), e))
    }

    @Test fun `e times d is 1 mod phi`() {
        val k = keyFrom(b(1009), b(2003), b(65537))
        assertEquals(BigInteger.ONE, b(65537) * k.d % b(1008 * 2002))
    }

    @Test fun `decrypt undoes encrypt for every small message`() {
        val k = keyFrom(b(61), b(53), e)
        for (m in 0L until 3233L) assertEquals("m = $m", b(m), decrypt(encrypt(b(m), e, k.n), k.d, k.n))
    }

    @Test fun `65 encrypts to 2790`() {
        assertEquals(b(2790), encrypt(b(65), e, b(3233)))
    }

    @Test fun `a forged ciphertext decrypts to k times m`() {
        val k = keyFrom(b(61), b(53), e)
        val c = encrypt(b(65), e, k.n)
        assertEquals("doubled", b(130), decrypt(forge(c, b(2), e, k.n), k.d, k.n))
        assertEquals("times 10, mod n", b(650), decrypt(forge(c, b(10), e, k.n), k.d, k.n))
    }
}
