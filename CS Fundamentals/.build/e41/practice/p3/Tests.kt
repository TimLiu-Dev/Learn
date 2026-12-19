import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveTest {
    private val g = Pt(0, 14)
    private fun onCurve(p: Pt) = Math.floorMod(p.y * p.y - (p.x * p.x * p.x + A * p.x + B), P) == 0L

    @Test fun `O is the zero, and P plus minus P is O`() {
        assertEquals(g, add(null, g))
        assertEquals(g, add(g, null))
        assertNull(add(g, Pt(0, 83)))
    }

    @Test fun `doubling uses the tangent`() {
        assertEquals(Pt(86, 53), add(g, g))
    }

    @Test fun `adding different points uses the chord`() {
        assertEquals(Pt(38, 59), add(g, Pt(86, 53)))
    }

    @Test fun `every multiple stays on the curve, and 103 G is O`() {
        for (k in 1L..102L) { val p = times(k, g); assertTrue("${k}G = $p", p != null && onCurve(p)) }
        assertNull("the group has 103 points", times(103, g))
    }

    @Test fun `ECDH, a(bG) equals b(aG)`() {
        assertEquals(times(29, times(71, g)), times(71, times(29, g)))
        assertEquals("addition is the same as repeated adding", add(add(g, g), add(g, g)), times(4, g))
    }
}
