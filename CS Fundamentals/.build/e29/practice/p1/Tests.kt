import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CosineTest {
    @Test fun `dot multiplies matching entries and adds them up`() {
        assertEquals(24.0, dot(doubleArrayOf(3.0, 4.0), doubleArrayOf(4.0, 3.0)), 1e-12)
        assertEquals("perpendicular vectors", 0.0, dot(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 5.0)), 1e-12)
    }

    @Test fun `different sizes are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { dot(doubleArrayOf(1.0, 2.0), doubleArrayOf(1.0, 2.0, 3.0)) }
    }

    @Test fun `cosine measures the angle only`() {
        val a = doubleArrayOf(3.0, 4.0)
        assertEquals("(3,4) and (4,3)", 0.96, cosine(a, doubleArrayOf(4.0, 3.0)), 1e-12)
        assertEquals("same direction, 10 times longer", 1.0, cosine(a, doubleArrayOf(30.0, 40.0)), 1e-12)
        assertEquals("opposite direction", -1.0, cosine(a, doubleArrayOf(-3.0, -4.0)), 1e-12)
    }

    @Test fun `a zero vector gives 0 not NaN`() {
        assertEquals(0.0, cosine(doubleArrayOf(0.0, 0.0), doubleArrayOf(1.0, 2.0)), 0.0)
        assertEquals(0.0, cosine(doubleArrayOf(1.0, 2.0), doubleArrayOf(0.0, 0.0)), 0.0)
    }

    @Test fun `the best match is the closest direction, not the longest document`() {
        // word counts for [kotlin, java, coffee, island]
        val docs = listOf(
            doubleArrayOf(0.0, 8.0, 2.0, 30.0),                 // Java travel guide: dot 8
            doubleArrayOf(3.0, 3.0, 0.0, 0.0),                  // Kotlin vs Java note: dot 6
            doubleArrayOf(0.0, 5.0, 40.0, 0.0),                 // coffee blog: dot 5
        )
        assertEquals("index of the best document for \"kotlin java\"", 1, mostSimilar(doubleArrayOf(1.0, 1.0, 0.0, 0.0), docs))
        assertEquals("index of the best document for \"coffee\"", 2, mostSimilar(doubleArrayOf(0.0, 0.0, 1.0, 0.0), docs))
    }
}
