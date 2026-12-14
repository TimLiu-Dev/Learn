import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.acos
import kotlin.random.Random

class SignatureTest {
    private val planes = listOf(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 1.0), doubleArrayOf(1.0, 1.0))

    @Test fun `each plane sets one bit`() {
        assertEquals("bits 0, 1 and 2 all set", 0b111, signature(doubleArrayOf(2.0, 3.0), planes))
        assertEquals("only plane 1 is on the positive side", 0b010, signature(doubleArrayOf(-2.0, 1.0), planes))
    }

    @Test fun `a point exactly on a plane counts as positive`() {
        assertEquals(0b111, signature(doubleArrayOf(0.0, 1.0), planes))
    }

    @Test fun `hamming counts differing bits`() {
        assertEquals(0, hamming(0b1011, 0b1011))
        assertEquals(3, hamming(0b1011, 0b0110))
    }

    @Test fun `the estimate is the differing fraction of 180 degrees`() {
        assertEquals(135.0, estimateAngle(0b1011, 0b0110, 4), 1e-9)
    }

    @Test fun `with many planes the estimate is close to the real angle`() {
        val rnd = Random(5)
        val many = List(31) { DoubleArray(16) { rnd.nextDouble(-1.0, 1.0) } }   // roughly random directions
        val u = DoubleArray(16) { if (it == 0) 1.0 else 0.0 }
        val v = DoubleArray(16) { if (it == 0) 1.0 else if (it == 1) 1.0 else 0.0 }  // 45 degrees from u
        val real = acos(1 / Math.sqrt(2.0)) * 180 / PI
        val est = estimateAngle(signature(u, many), signature(v, many), 31)
        assertEquals("estimate $est vs real $real", real, est, 30.0)
    }
}
