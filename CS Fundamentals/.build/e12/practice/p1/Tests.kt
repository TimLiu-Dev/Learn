import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class TopKTest {
    private fun v(vararg x: Double) = x

    @Test fun `same direction scores 1 whatever the length`() {
        assertEquals(1.0, cosine(v(3.0, 4.0), v(6.0, 8.0)), 1e-9)
    }

    @Test fun `orthogonal vectors score 0`() {
        assertEquals(0.0, cosine(v(1.0, 0.0), v(0.0, 5.0)), 1e-9)
    }

    @Test fun `a zero vector is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { cosine(v(0.0, 0.0), v(1.0, 1.0)) }
    }

    @Test fun `length does not win, direction does`() {
        val data = listOf(v(10.0, 9.0), v(1.0, 0.1), v(0.0, 1.0))   // the long one points the wrong way
        assertEquals(listOf(1, 0), topK(data, v(1.0, 0.0), 2))
    }

    @Test fun `ties go to the lower index`() {
        assertEquals(listOf(1, 3), topK(listOf(v(0.0, 1.0), v(2.0, 0.0), v(-1.0, 0.0), v(5.0, 0.0)), v(1.0, 0.0), 2))
    }

    @Test fun `matches sorting everything`() {
        val rnd = Random(3)
        val data = List(500) { DoubleArray(8) { rnd.nextDouble(-1.0, 1.0) } }
        val q = DoubleArray(8) { rnd.nextDouble(-1.0, 1.0) }
        val expected = data.indices.sortedByDescending { cosine(data[it], q) }.take(5)
        assertEquals(expected, topK(data, q, 5))
    }

    @Test fun `k larger than the data returns everything`() {
        assertEquals(listOf(0, 1), topK(listOf(v(1.0, 0.0), v(0.0, 1.0)), v(1.0, 0.0), 10))
    }
}
