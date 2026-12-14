import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplingTest {
    private val logits = doubleArrayOf(2.0, 1.0, 0.0)

    @Test fun `softmax at T = 1 matches the formula`() {
        assertArrayEquals(doubleArrayOf(0.6652, 0.2447, 0.0900), softmax(logits, 1.0), 1e-4)
    }

    @Test fun `a lower temperature sharpens, a higher one flattens`() {
        assertTrue("T = 0.5 should give the top token more than 0.6652", softmax(logits, 0.5)[0] > 0.8)
        assertTrue("T = 5 should give the top token less than 0.6652", softmax(logits, 5.0)[0] < 0.45)
    }

    @Test fun `huge logits do not overflow`() {
        val probs = softmax(doubleArrayOf(1000.0, 999.0), 1.0)
        assertEquals(0.7311, probs[0], 1e-4)
    }

    @Test fun `top-p keeps the token that crosses p`() {
        // 0.5 + 0.3 = 0.8 is below 0.85, so "0.15" must stay in; 0.05 goes.
        assertArrayEquals(doubleArrayOf(0.15 / 0.95, 0.5 / 0.95, 0.0, 0.3 / 0.95), topP(doubleArrayOf(0.15, 0.5, 0.05, 0.3), 0.85), 1e-9)
    }

    @Test fun `top-p with p = 1 keeps everything`() {
        val probs = doubleArrayOf(0.1, 0.2, 0.7)
        assertArrayEquals(probs, topP(probs, 1.0), 1e-9)
    }
}
