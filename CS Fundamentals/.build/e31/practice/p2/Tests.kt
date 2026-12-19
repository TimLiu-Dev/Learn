import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class StripsTest {
    @Test fun `trapezoid is exact on a straight line`() {
        assertEquals("area under 3x + 1 on [0, 2]", 8.0, trapezoid({ 3 * it + 1 }, 0.0, 2.0, 1), 1e-12)
    }

    @Test fun `simpson is exact on a cubic with 2 strips`() {
        assertEquals("area under x³ on [0, 4]", 64.0, simpson({ it * it * it }, 0.0, 4.0, 2), 1e-9)
    }

    @Test fun `simpson rejects an odd number of strips`() {
        assertThrows(IllegalArgumentException::class.java) { simpson(::sin, 0.0, PI, 7) }
    }

    @Test fun `simpson gets the area under sin close with 10 strips`() {
        val err = abs(simpson(::sin, 0.0, PI, 10) - 2.0)
        assertTrue("error was $err", err < 2e-4)
    }

    @Test fun `doubling n makes the trapezoid error about 4 times smaller`() {
        val e10 = abs(trapezoid(::sin, 0.0, PI, 10) - 2.0)
        val e20 = abs(trapezoid(::sin, 0.0, PI, 20) - 2.0)
        assertEquals("error(10) / error(20)", 4.0, e10 / e20, 0.05)
    }
}
