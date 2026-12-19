import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SphereTest {
    private val ahead = V(0.0, 0.0, -1.0)
    private val ball = V(0.0, 0.0, -5.0)

    @Test fun `a ray straight at the sphere hits its near side`() {
        val t = hit(V(0.0, 0.0, 0.0), ahead, ball, 1.0)
        assertNotNull("should hit", t); assertEquals(4.0, t!!, 1e-12)
    }

    @Test fun `a ray that passes beside the sphere misses`() {
        assertNull(hit(V(2.0, 0.0, 0.0), ahead, ball, 1.0))
    }

    @Test fun `a sphere behind the ray is not hit`() {
        assertNull(hit(V(0.0, 0.0, 0.0), V(0.0, 0.0, 1.0), ball, 1.0))
    }

    @Test fun `a ray starting inside hits the far side`() {
        val t = hit(V(0.0, 0.0, -5.0), ahead, ball, 1.0)
        assertNotNull("a reflection or refraction ray can start inside", t); assertEquals(1.0, t!!, 1e-12)
    }

    @Test fun `a ray leaving the surface does not hit it again`() {
        // a hit point that rounding put a hair inside the sphere, heading back out
        assertNull("t is about 1e-12: that's the surface itself (shadow acne)", hit(V(0.0, 0.0, -4.0 - 1e-12), V(0.0, 0.0, 1.0), ball, 1.0))
    }

    @Test fun `reflect bounces off a floor`() {
        val r = reflect(V(0.6, -0.8, 0.0), V(0.0, 1.0, 0.0))
        assertEquals("x", 0.6, r.x, 1e-12); assertEquals("y flips", 0.8, r.y, 1e-12); assertEquals("z", 0.0, r.z, 1e-12)
    }
}
