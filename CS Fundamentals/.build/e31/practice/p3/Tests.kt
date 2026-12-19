import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class NewtonTest {
    @Test fun `finds the square root of 2 in a handful of steps`() {
        val r = newton({ it * it - 2 }, { 2 * it }, 1.0)
        assertEquals(sqrt(2.0), r.x, 1e-15)
        assertTrue("took ${r.steps} steps; Newton doubles the correct digits each step", r.steps <= 7)
    }

    @Test fun `finds the cube root of 10`() {
        val r = newton({ it * it * it - 10 }, { 3 * it * it }, 2.0)
        assertEquals(10.0, r.x * r.x * r.x, 1e-12)
    }

    @Test fun `a flat tangent throws ArithmeticException`() {
        // f'(0) = 0 for x² − 2, so the first step would divide by zero
        assertThrows(ArithmeticException::class.java) { newton({ it * it - 2 }, { 2 * it }, 0.0) }
    }

    @Test fun `a start that cycles throws IllegalStateException`() {
        // x³ − 2x + 2 from 0 bounces 0, 1, 0, 1, ... forever
        assertThrows(IllegalStateException::class.java) { newton({ it * it * it - 2 * it + 2 }, { 3 * it * it - 2 }, 0.0) }
    }

    @Test fun `the same start from the other side also converges`() {
        val r = newton({ it * it * it - 2 * it + 2 }, { 3 * it * it - 2 }, -2.0)
        assertEquals("f at the root", 0.0, r.x * r.x * r.x - 2 * r.x + 2, 1e-12)
    }
}
