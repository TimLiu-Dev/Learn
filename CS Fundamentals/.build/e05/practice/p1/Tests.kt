import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SelectTest {
    @Test fun `smallest, median and largest of a small array`() {
        val a = intArrayOf(7, 2, 9, 4, 1)
        assertEquals(1, select(a.copyOf(), 0, Random(1)))
        assertEquals(4, select(a.copyOf(), 2, Random(1)))
        assertEquals(9, select(a.copyOf(), 4, Random(1)))
    }

    @Test fun `duplicates count as separate positions`() {
        assertEquals("sorted: [3, 3, 3, 5]", 3, select(intArrayOf(3, 5, 3, 3), 2, Random(1)))
    }

    @Test fun `k out of range is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { select(intArrayOf(1, 2), 2, Random(1)) }
    }

    @Test fun `matches sorting on 300 random arrays`() {
        val rnd = Random(5)
        repeat(300) { t ->
            val a = IntArray(1 + rnd.nextInt(40)) { rnd.nextInt(20) - 10 }
            val k = rnd.nextInt(a.size)
            assertEquals("array $t ${a.toList()} k=$k", a.sorted()[k], select(a.copyOf(), k, rnd))
        }
    }

    @Test(timeout = 2000) fun `a sorted array of 200,000 is fast`() {
        val a = IntArray(200_000) { it }
        assertEquals(100_000, select(a, 100_000, Random(5)))
    }
}
