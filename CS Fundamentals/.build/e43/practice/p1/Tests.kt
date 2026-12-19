import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.tanh

class BackwardTest {
    @Test fun `a product sends each factor the other one`() {
        val a = Value(2.0); val b = Value(-3.0)
        (a * b).backward()
        assertEquals("dc/da", -3.0, a.grad, 1e-12)
        assertEquals("dc/db", 2.0, b.grad, 1e-12)
    }

    @Test fun `tanh scales by one minus its output squared`() {
        val x = Value(0.5)
        x.tanh().backward()
        val t = tanh(0.5)
        assertEquals(1 - t * t, x.grad, 1e-12)
    }

    @Test fun `a value used twice gets both contributions`() {
        val x = Value(3.0)
        (x * x).backward()
        assertEquals("d(x*x)/dx at x = 3 should be 2x", 6.0, x.grad, 1e-12)
    }

    @Test fun `a neuron matches finite differences`() {
        fun f(w: Double, x: Double, b: Double) = tanh(w * x + b)
        val w = Value(0.7); val x = Value(-1.2); val b = Value(0.4)
        (w * x + b).tanh().backward()
        val h = 1e-6
        assertEquals("dw", (f(0.7 + h, -1.2, 0.4) - f(0.7 - h, -1.2, 0.4)) / (2 * h), w.grad, 1e-7)
        assertEquals("dx", (f(0.7, -1.2 + h, 0.4) - f(0.7, -1.2 - h, 0.4)) / (2 * h), x.grad, 1e-7)
        assertEquals("db", (f(0.7, -1.2, 0.4 + h) - f(0.7, -1.2, 0.4 - h)) / (2 * h), b.grad, 1e-7)
    }
}
