import java.util.Random
import java.util.TreeSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkipListTest {
    @Test fun `an empty list contains nothing`() {
        assertFalse(SkipList(Random(5)).contains(3))
    }

    @Test fun `finds what was inserted and nothing else`() {
        val s = SkipList(Random(5))
        for (k in listOf(30, 10, 20)) s.insert(k)
        assertEquals(listOf(true, true, true, false, false), listOf(10, 20, 30, 15, 31).map { s.contains(it) })
    }

    @Test fun `duplicates are ignored and the bottom lane is sorted`() {
        val s = SkipList(Random(5))
        for (k in listOf(5, 3, 5, 1, 3, 4)) s.insert(k)
        assertEquals(listOf(1, 3, 4, 5), s.keys())
    }

    @Test fun `agrees with TreeSet on 3000 random operations`() {
        val rnd = Random(5)
        val s = SkipList(Random(7))
        val oracle = TreeSet<Int>()
        repeat(3000) { t ->
            val k = rnd.nextInt(500)
            if (rnd.nextBoolean()) { s.insert(k); oracle.add(k) }
            else assertEquals("operation $t: contains($k)", oracle.contains(k), s.contains(k))
        }
        assertEquals(oracle.toList(), s.keys())
    }

    @Test fun `about half the keys reach lane 2`() {
        val s = SkipList(Random(5))
        for (k in 0 until 1000) s.insert(k)
        val sizes = s.laneSizes()
        assertTrue("lane sizes, bottom up: $sizes", sizes.size >= 2 && sizes[1] in 400..600)
    }
}
