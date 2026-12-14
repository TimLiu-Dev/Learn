import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class FenwickTest {
    @Test fun `a single add shows up in later prefixes only`() {
        val f = Fenwick(8)
        f.add(3, 5)
        assertEquals("prefixSum(3) covers a[0..2]", 0L, f.prefixSum(3))
        assertEquals(5L, f.prefixSum(4))
        assertEquals(5L, f.prefixSum(8))
    }

    @Test fun `range sums after several adds`() {
        val f = Fenwick(10)
        for ((i, v) in listOf(0 to 3L, 4 to 7L, 9 to -2L, 4 to 1L)) f.add(i, v)
        assertEquals("all", 9L, f.prefixSum(10))
        assertEquals("[4, 10)", 6L, f.rangeSum(4, 10))
        assertEquals("[1, 4)", 0L, f.rangeSum(1, 4))
    }

    @Test fun `the first and last slots work`() {
        val f = Fenwick(16)
        f.add(0, 1); f.add(15, 100)
        assertEquals(101L, f.prefixSum(16))
        assertEquals(1L, f.prefixSum(1))
    }

    @Test fun `agrees with a plain array on random operations`() {
        val rnd = Random(48)
        val n = 37
        val f = Fenwick(n)
        val a = LongArray(n)
        repeat(2000) {
            if (rnd.nextBoolean()) {
                val k = rnd.nextInt(n); val d = rnd.nextLong(-50, 51)
                f.add(k, d); a[k] += d
            } else {
                val from = rnd.nextInt(0, n + 1); val to = rnd.nextInt(from, n + 1)
                assertEquals("[$from, $to)", (from until to).sumOf { a[it] }, f.rangeSum(from, to))
            }
        }
    }
}
