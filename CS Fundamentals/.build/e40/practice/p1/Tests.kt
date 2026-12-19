import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProjectTest {
    private val identity = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0)

    @Test fun `the identity leaves a vector alone`() {
        assertArrayEquals(doubleArrayOf(1.0, 2.0, 3.0, 1.0), transform(identity, doubleArrayOf(1.0, 2.0, 3.0, 1.0)), 1e-12)
    }

    @Test fun `translate moves a point but not a direction`() {
        val t = translate(10.0, -2.0, 0.5)
        assertArrayEquals("point (1, 2, 3, w=1)", doubleArrayOf(11.0, 0.0, 3.5, 1.0), transform(t, doubleArrayOf(1.0, 2.0, 3.0, 1.0)), 1e-12)
        assertArrayEquals("direction (1, 2, 3, w=0)", doubleArrayOf(1.0, 2.0, 3.0, 0.0), transform(t, doubleArrayOf(1.0, 2.0, 3.0, 0.0)), 1e-12)
    }

    @Test fun `the centre and the corners of clip space land on the screen's centre and corners`() {
        assertEquals("centre", Pair(160.0, 120.0), toPixel(doubleArrayOf(0.0, 0.0, 0.0, 1.0), 320, 240))
        assertEquals("top right (y = +1 is the top row)", Pair(320.0, 0.0), toPixel(doubleArrayOf(1.0, 1.0, 0.0, 1.0), 320, 240))
        assertEquals("bottom left", Pair(0.0, 240.0), toPixel(doubleArrayOf(-1.0, -1.0, 0.0, 1.0), 320, 240))
    }

    @Test fun `dividing by w makes farther points closer to the centre`() {
        assertEquals("x = 2 at w = 4 is ndc 0.5", Pair(240.0, 120.0), toPixel(doubleArrayOf(2.0, 0.0, 0.0, 4.0), 320, 240))
    }

    @Test fun `a point behind the camera has no pixel`() {
        assertNull("w = -2", toPixel(doubleArrayOf(0.5, 0.5, 0.0, -2.0), 320, 240))
        assertNull("w = 0", toPixel(doubleArrayOf(0.5, 0.5, 0.0, 0.0), 320, 240))
    }
}
