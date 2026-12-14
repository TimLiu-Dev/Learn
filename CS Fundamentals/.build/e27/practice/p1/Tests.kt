import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageTest {
    private fun path(s: String) = s.split(" ")

    @Test fun `edges counts each step between locations`() {
        assertEquals(mapOf("A>B" to 2, "B>C" to 1, "C>A" to 1), edges(path("A B C A B")))
        assertEquals(emptyMap<String, Int>(), edges(path("A")))
    }

    @Test fun `hit counts fall into AFL's eight buckets`() {
        val counts = listOf(1, 2, 3, 4, 7, 8, 15, 16, 31, 32, 127, 128, 5000)
        assertEquals(listOf(1, 2, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8), counts.map { bucket(it) })
    }

    @Test fun `a new edge is interesting, the same path again is not`() {
        val cov = CoverageMap()
        assertTrue(cov.interesting(path("A B C D E")))
        assertFalse("same path, nothing new", cov.interesting(path("A B C D E")))
        assertTrue("C>A and A>E are new edges", cov.interesting(path("A B C A E")))
    }

    @Test fun `running an edge more often can be interesting`() {
        val cov = CoverageMap()
        cov.interesting(path("A B C D E"))
        cov.interesting(path("A B C A E"))
        assertTrue("A>B now runs 3 times: a new bucket", cov.interesting(path("A B C A B C A B C D E")))
    }

    @Test fun `a loop going from 47 to 48 rounds is not interesting`() {
        val cov = CoverageMap()
        cov.interesting(List(48) { "L" })                        // L>L runs 47 times
        assertFalse("47 and 48 are both in bucket 32-127", cov.interesting(List(49) { "L" }))
    }
}
