import org.junit.Assert.assertEquals
import org.junit.Test

class SteadyTest {
    @Test fun `cov of a window`() {
        assertEquals(0.0, cov(doubleArrayOf(5.0, 5.0, 5.0)), 1e-12)
        assertEquals("sd 2 over mean 12", 2.0 / 12, cov(doubleArrayOf(10.0, 12.0, 14.0)), 1e-12)
    }

    @Test fun `steady state starts after the warm-up`() {
        val t = doubleArrayOf(31.0, 18.0, 12.5, 10.1, 10.0, 10.05, 10.0, 9.98)
        assertEquals(3, steadyStart(t, 3, 0.02))
    }

    @Test fun `a window that is steady from the start`() {
        assertEquals(0, steadyStart(doubleArrayOf(7.8, 7.9, 7.8, 7.9), 4, 0.02))
    }

    @Test fun `noise that never settles gives -1`() {
        assertEquals(-1, steadyStart(doubleArrayOf(10.0, 14.0, 9.0, 13.0, 10.0, 15.0), 3, 0.02))
        assertEquals("fewer iterations than k", -1, steadyStart(doubleArrayOf(10.0, 10.0), 3, 0.02))
    }
}
