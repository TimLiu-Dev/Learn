import org.junit.Assert.*
import org.junit.Test

class VectorModelTest {
    @Test fun `lane counts follow from the bit widths`() {
        assertEquals("128-bit NEON, float", 4, laneCount(128, 32))
        assertEquals("256-bit AVX2, int", 8, laneCount(256, 32))
        assertEquals("512-bit AVX-512, byte", 64, laneCount(512, 8))
    }

    @Test fun `loopBound leaves a tail smaller than one vector`() {
        assertEquals(8, loopBound(10, 4))
        assertEquals(8, loopBound(8, 4))
        assertEquals("fewer elements than lanes: no vector steps at all", 0, loopBound(3, 4))
    }

    @Test fun `the vector sum of 1 to 10 is 55, tail included`() {
        val a = FloatArray(10) { (it + 1).toFloat() }
        assertEquals(55f, vectorSum(a, 4), 0f)
    }

    @Test fun `an array shorter than a vector is all tail`() {
        assertEquals(6f, vectorSum(floatArrayOf(1f, 2f, 3f), 4), 0f)
    }

    @Test fun `float addition is not associative, so lanes change the answer`() {
        val a = floatArrayOf(1e8f, 1f, -1e8f, 1f)
        assertEquals("sequential: 1e8 + 1 rounds back to 1e8", 1f, sequentialSum(a), 0f)
        assertEquals("two lanes: (1e8 + -1e8) + (1 + 1)", 2f, vectorSum(a, 2), 0f)
    }
}
