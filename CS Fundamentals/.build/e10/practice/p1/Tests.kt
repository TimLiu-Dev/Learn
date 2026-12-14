import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.tanh

class GradCheckTest {
    // f(a, b) = a^2 + 3ab, so df/da = 2a + 3b and df/db = 3a
    private val f = { x: DoubleArray -> x[0] * x[0] + 3 * x[0] * x[1] }

    @Test fun `numeric gradient matches the calculus`() {
        assertArrayEquals(doubleArrayOf(2 * 2.0 + 3 * -1.0, 3 * 2.0), numericGradient(f, doubleArrayOf(2.0, -1.0)), 1e-6)
    }

    @Test fun `the input point is left unchanged`() {
        val x = doubleArrayOf(2.0, -1.0, 0.5)
        numericGradient({ it.sum() * it.sum() }, x)
        assertArrayEquals(doubleArrayOf(2.0, -1.0, 0.5), x, 0.0)
    }

    @Test fun `relative error handles zeros and scale`() {
        assertEquals(0.0, relativeError(0.0, 0.0), 0.0)
        assertEquals(0.01, relativeError(100.0, 99.0), 1e-12)
        assertEquals(1.0, relativeError(1e-3, 0.0), 1e-12)
    }

    @Test fun `the check catches a backprop that forgets tanh's derivative`() {
        // one neuron: loss = (tanh(w * x) - y)^2 with x = 0.8, y = 0.3
        val loss = { w: DoubleArray -> val e = tanh(w[0] * 0.8) - 0.3; e * e }
        val w = doubleArrayOf(1.5)
        val h = tanh(w[0] * 0.8)
        val correct = 2 * (h - 0.3) * (1 - h * h) * 0.8
        val buggy = 2 * (h - 0.3) * 0.8
        val numeric = numericGradient(loss, w)[0]
        assertTrue("correct backprop should agree", relativeError(correct, numeric) < 1e-7)
        assertTrue("buggy backprop should be caught", relativeError(buggy, numeric) > 1e-2)
    }
}
