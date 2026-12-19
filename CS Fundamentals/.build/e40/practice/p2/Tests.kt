import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverTest {
    private fun t(vararg xy: Double) = xy

    // How many of the triangles cover each pixel of a w x h grid, as rows of digits.
    private fun counts(w: Int, h: Int, vararg tris: DoubleArray) =
        (0 until h).joinToString("/") { y -> (0 until w).joinToString("") { x -> tris.count { covers(it, x, y) }.toString() } }

    @Test fun `edge is positive on one side, negative on the other, zero on the line`() {
        assertEquals(4.0, edge(0.0, 0.0, 0.0, 4.0, 1.0, 2.0), 0.0)
        assertEquals(-4.0, edge(0.0, 0.0, 0.0, 4.0, -1.0, 2.0), 0.0)
        assertEquals(0.0, edge(0.0, 0.0, 4.0, 4.0, 2.0, 2.0), 0.0)
    }

    @Test fun `a pixel well inside is covered and one outside is not, in either winding`() {
        val a = t(0.0, 0.0, 8.0, 0.0, 0.0, 8.0); val b = t(0.0, 0.0, 0.0, 8.0, 8.0, 0.0)
        assertTrue("(1, 1) in a", covers(a, 1, 1)); assertTrue("(1, 1) in b", covers(b, 1, 1))
        assertFalse("(6, 6) in a", covers(a, 6, 6)); assertFalse("(6, 6) in b", covers(b, 6, 6))
    }

    @Test fun `a square cut along its diagonal draws every pixel exactly once`() {
        val ones = List(4) { "1111" }.joinToString("/")
        assertEquals(ones, counts(4, 4, t(0.0, 0.0, 4.0, 0.0, 4.0, 4.0), t(0.0, 0.0, 4.0, 4.0, 0.0, 4.0)))
        assertEquals("other winding", ones, counts(4, 4, t(0.0, 0.0, 4.0, 4.0, 4.0, 0.0), t(0.0, 0.0, 4.0, 4.0, 0.0, 4.0)))
    }

    @Test fun `a shared horizontal edge through pixel centres is drawn exactly once`() {
        val up = t(0.0, 2.5, 8.0, 2.5, 4.0, -6.0); val down = t(0.0, 2.5, 8.0, 2.5, 4.0, 11.0)
        assertEquals("row 2 sits exactly on the shared edge", "11111111", counts(8, 5, up, down).split("/")[2])
    }

    @Test fun `a flat triangle covers nothing`() {
        assertEquals("000/000/000", counts(3, 3, t(0.0, 0.0, 1.5, 1.5, 3.0, 3.0)))
    }
}
