import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class MatmulTest {
    private val a = doubleArrayOf(1.0, 2.0, 3.0, 4.0)          // [[1, 2], [3, 4]]
    private val b = doubleArrayOf(0.0, 1.0, 1.0, 0.0)          // [[0, 1], [1, 0]]: swaps columns from the right

    @Test fun `a 2x2 product matches the hand calculation`() {
        assertArrayEquals(doubleArrayOf(2.0, 1.0, 4.0, 3.0), matmul(a, 2, 2, b, 2), 1e-12)
    }

    @Test fun `order matters`() {
        val ab = matmul(a, 2, 2, b, 2)
        val ba = matmul(b, 2, 2, a, 2)
        assertArrayEquals("BA swaps rows instead", doubleArrayOf(3.0, 4.0, 1.0, 2.0), ba, 1e-12)
        assertFalse("AB and BA should differ", ab.contentEquals(ba))
    }

    @Test fun `a 2x3 matrix times a 3x2 matrix is 2x2`() {
        val m = doubleArrayOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0)        // [[1, 2, 3], [4, 5, 6]]
        val n = doubleArrayOf(7.0, 8.0, 9.0, 10.0, 11.0, 12.0)     // [[7, 8], [9, 10], [11, 12]]
        assertArrayEquals(doubleArrayOf(58.0, 64.0, 139.0, 154.0), matmul(m, 2, 3, n, 2), 1e-12)
    }

    @Test fun `transpose turns rows into columns`() {
        val m = doubleArrayOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0)        // 2 x 3
        assertArrayEquals(doubleArrayOf(1.0, 4.0, 2.0, 5.0, 3.0, 6.0), transpose(m, 2, 3), 0.0)
        assertArrayEquals("transposing twice gives m back", m, transpose(transpose(m, 2, 3), 3, 2), 0.0)
    }

    @Test fun `wrong sizes are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { matmul(a, 2, 2, doubleArrayOf(1.0, 2.0, 3.0), 2) }
        assertThrows(IllegalArgumentException::class.java) { matmul(doubleArrayOf(1.0, 2.0, 3.0), 2, 2, b, 2) }
    }
}
