import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// A stand-in for the AES-GCM keystream of one (key, nonce) pair
fun keystream(seed: Int, n: Int) = Random(seed).nextBytes(n)
fun xorWith(p: ByteArray, ks: ByteArray) = ByteArray(p.size) { (p[it].toInt() xor ks[it].toInt()).toByte() }

class MisuseTest {
    @Test fun `a reused nonce gives away the second message`() {
        val ks = keystream(7, 64)
        val p1 = "Meet at the bridge at 9pm".toByteArray()
        val p2 = "Bring the key to the boss".toByteArray()
        val got = recover(xorWith(p1, ks), xorWith(p2, ks), p1)
        assertEquals("Bring the key to the boss", got.decodeToString())
    }

    @Test fun `you only learn as much as you know`() {
        val ks = keystream(8, 64)
        val p1 = "short".toByteArray()
        val p2 = "a much longer secret".toByteArray()
        assertEquals("a muc", recover(xorWith(p1, ks), xorWith(p2, ks), p1).decodeToString())
    }

    @Test fun `ECB on a repeated block is spotted`() {
        val block = Random(1).nextBytes(16)
        val ct = Random(2).nextBytes(32) + block + Random(3).nextBytes(16) + block
        assertTrue("block 2 and block 4 are equal", looksLikeEcb(ct))
    }

    @Test fun `random-looking ciphertext is not flagged`() {
        assertFalse(looksLikeEcb(Random(4).nextBytes(16 * 50)))
    }

    @Test fun `repeats must line up on block boundaries`() {
        val block = Random(5).nextBytes(16)
        val ct = block + Random(6).nextBytes(1) + block + Random(7).nextBytes(15)
        assertFalse("the second copy starts at byte 17, not 16", looksLikeEcb(ct))
    }
}
