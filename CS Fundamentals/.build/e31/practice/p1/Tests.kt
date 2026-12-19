import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class SlopeTest {
    @Test fun `the slope of x squared at 3 is 6`() {
        assertEquals(6.0, central({ it * it }, 3.0, 1e-3), 1e-9)
    }

    @Test fun `on a cubic the central difference is off by exactly h squared`() {
        // (x³)' = 3x², so 12 at x = 2; the central formula gives 12 + h²
        assertEquals("central slope of x³ at 2 with h = 0.1", 12.01, central({ it * it * it }, 2.0, 0.1), 1e-9)
    }

    @Test fun `central beats forward at the same h`() {
        val err = abs(central(::sin, 1.0, 1e-3) - cos(1.0))
        assertTrue("error with h = 1e-3 was $err; the forward difference gives about 4e-4", err < 1e-6)
    }

    @Test fun `the best step for sin at 1 is 1e-5, not the smallest`() {
        assertEquals(1e-5, bestStep(::sin, ::cos, 1.0), 1e-7)
    }

    @Test fun `the best step for exp at 0 is between 1e-7 and 1e-3`() {
        val h = bestStep(::exp, ::exp, 0.0)
        assertTrue("got h = $h", h > 1e-7 && h < 1e-3)
    }
}
