import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NearestTest {
    private val pts = listOf(Pt(2.0, 3.0), Pt(5.0, 4.0), Pt(9.0, 6.0), Pt(4.0, 7.0), Pt(8.0, 1.0), Pt(7.0, 2.0))

    @Test fun `the classic six points`() {
        val root = build(pts.toMutableList())
        assertEquals(Pt(8.0, 1.0), nearest(root, Pt(9.0, 2.0), null))
        assertEquals(Pt(2.0, 3.0), nearest(root, Pt(0.0, 0.0), null))
        assertEquals("a query on a point finds it", Pt(4.0, 7.0), nearest(root, Pt(4.0, 7.0), null))
    }

    @Test fun `an empty tree gives null`() {
        assertNull(nearest(build(mutableListOf()), Pt(1.0, 1.0), null))
    }

    @Test fun `the answer may be across the split`() {
        val root = build(mutableListOf(Pt(5.0, 0.0), Pt(4.0, 10.0), Pt(6.0, 0.5), Pt(0.0, 0.0)))
        assertEquals(Pt(5.0, 0.0), nearest(root, Pt(4.9, 0.2), null))
    }

    @Test fun `agrees with brute force on random points`() {
        val rnd = Random(2)
        repeat(50) {
            val ps = List(rnd.nextInt(1, 200)) { Pt(rnd.nextDouble(10.0), rnd.nextDouble(10.0)) }
            val root = build(ps.toMutableList())
            repeat(20) {
                val q = Pt(rnd.nextDouble(-1.0, 11.0), rnd.nextDouble(-1.0, 11.0))
                val expected = ps.minOf { q.dist2(it) }
                assertEquals("query $q", expected, q.dist2(nearest(root, q, null)!!), 0.0)
            }
        }
    }

    @Test fun `pruning skips most of a big tree`() {
        val rnd = Random(3)
        val root = build(MutableList(20_000) { Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)) })
        visited = 0
        repeat(100) { nearest(root, Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)), null) }
        assertTrue("visited ${visited / 100} nodes per query; a good search needs well under 200", visited / 100 < 200)
    }
}
