import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AdamTest {
    @Test fun `the first step is about lr for any gradient size`() {
        val w = doubleArrayOf(0.0, 0.0, 0.0)
        Adam(3, lr = 0.01).step(w, doubleArrayOf(0.001, -5.0, 1000.0))
        assertArrayEquals("each weight moves by lr against its gradient's sign", doubleArrayOf(-0.01, 0.01, -0.01), w, 1e-5)
    }

    @Test fun `a zero gradient leaves the weight alone`() {
        val w = doubleArrayOf(2.5)
        Adam(1).step(w, doubleArrayOf(0.0))
        assertEquals(2.5, w[0], 0.0)
    }

    @Test fun `two steps match the algorithm by hand`() {
        val w = doubleArrayOf(0.0)
        val adam = Adam(1, lr = 0.1)
        adam.step(w, doubleArrayOf(1.0))
        assertEquals("after step 1", -0.1, w[0], 1e-6)
        adam.step(w, doubleArrayOf(-1.0))
        // m = 0.9*0.1 - 0.1 = -0.01, so m-hat = -0.01/0.19; v-hat = 1
        assertEquals("after step 2", -0.1 + 0.1 * 0.01 / 0.19, w[0], 1e-6)
        assertEquals("t counts the steps", 2, adam.t)
    }

    @Test fun `it walks down a parabola`() {
        val w = doubleArrayOf(0.0)
        val adam = Adam(1, lr = 0.05)
        repeat(400) { adam.step(w, doubleArrayOf(2 * (w[0] - 3))) }   // f(w) = (w - 3)²
        assertTrue("w should end near 3 but was ${w[0]}", abs(w[0] - 3) < 0.05)
    }
}
