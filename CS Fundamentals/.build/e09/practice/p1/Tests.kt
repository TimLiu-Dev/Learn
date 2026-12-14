import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GradientStepTest {
    private val xs = doubleArrayOf(1.0, 2.0, 3.0)
    private val ys = doubleArrayOf(2.0, 4.0, 6.0)     // exactly y = 2x

    @Test fun `one step from zero matches the hand calculation`() {
        // errors are -2, -4, -6, so dw = 2/3 * -28 = -18.667 and db = 2/3 * -12 = -8
        val (w, b) = step(xs, ys, 0.0, 0.0, 0.1)
        assertEquals("w after one step", 1.8667, w, 1e-4)
        assertEquals("b after one step", 0.8, b, 1e-4)
    }

    @Test fun `a step at the minimum does not move`() {
        val (w, b) = step(xs, ys, 2.0, 0.0, 0.1)
        assertEquals(2.0, w, 1e-12)
        assertEquals(0.0, b, 1e-12)
    }

    @Test fun `fit finds the line y = 2x`() {
        val (w, b) = fit(xs, ys, 0.05, 2000)
        assertEquals("w", 2.0, w, 1e-3)
        assertEquals("b", 0.0, b, 1e-3)
    }

    @Test fun `fit agrees with the closed form on noisy data`() {
        val x = DoubleArray(10) { it.toDouble() }
        val noise = doubleArrayOf(0.3, -0.5, 0.1, 0.4, -0.2, -0.6, 0.5, 0.0, -0.1, 0.2)
        val y = DoubleArray(10) { 3 * x[it] + 2 + noise[it] }
        val mx = x.average()
        val my = y.average()
        val wStar = x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / x.indices.sumOf { (x[it] - mx) * (x[it] - mx) }
        val bStar = my - wStar * mx
        val (w, b) = fit(x, y, 0.01, 5000)
        assertEquals("w vs closed form", wStar, w, 1e-4)
        assertEquals("b vs closed form", bStar, b, 1e-4)
    }

    @Test fun `a learning rate that is too big blows up`() {
        val (w, _) = fit(xs, ys, 0.5, 50)
        assertTrue("lr = 0.5 should diverge, but w = $w", abs(w) > 1e6 || w.isNaN())
    }
}
