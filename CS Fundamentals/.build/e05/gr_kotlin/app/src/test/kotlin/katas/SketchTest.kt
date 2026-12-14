package katas

import java.util.Random
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SketchTest {
    private fun skewed(n: Int, rnd: Random) = List(n) { "k" + Math.floor(5000 * Math.pow(rnd.nextDouble(), 3.0)).toInt() }

    @Test fun `count-min never underestimates`() {
        val cm = CountMin(0.001, 0.01)
        val exact = HashMap<String, Int>()
        for (k in skewed(100_000, Random(5))) { cm.add(k); exact.merge(k, 1, Int::plus) }
        assertTrue(exact.all { (k, c) -> cm.estimate(k) >= c })
    }

    @Test fun `count-min is within epsilon n for all but delta of the keys`() {
        val cm = CountMin(0.001, 0.01)
        val exact = HashMap<String, Int>()
        for (k in skewed(100_000, Random(5))) { cm.add(k); exact.merge(k, 1, Int::plus) }
        val bad = exact.count { (k, c) -> cm.estimate(k) - c > 0.001 * 100_000 }
        assertTrue(bad <= 0.01 * exact.size, "$bad of ${exact.size} keys over the bound")
    }

    @Test fun `HyperLogLog is within 3 standard errors on 10 seeded sets`() {
        val rnd = Random(5)
        repeat(10) { t ->
            val ids = HashSet<String>()
            val h = Hll(14)
            while (ids.size < 50_000) { val id = "id-" + rnd.nextLong(); ids += id; h.add(id) }
            val err = abs(h.estimate() - ids.size) / ids.size
            assertTrue(err < 3 * 1.04 / 128, "set $t: error ${100 * err}%")
        }
    }

    @Test fun `HyperLogLog ignores repeats`() {
        val once = Hll(12); val many = Hll(12)
        for (i in 0 until 1_000) { once.add("u$i"); repeat(5) { many.add("u$i") } }
        assertEquals(once.estimate(), many.estimate())
    }

    @Test fun `merging equals one sketch of the union`() {
        val a = Hll(12); val b = Hll(12); val both = Hll(12)
        for (i in 0 until 30_000) { a.add("u$i"); both.add("u$i") }
        for (i in 20_000 until 50_000) { b.add("u$i"); both.add("u$i") }
        assertEquals(both.estimate(), a.merge(b).estimate())
    }

    @Test fun `heavy hitters find the true top 10 and never undercount`() {
        val hitters = HeavyHitters(10)
        val exact = HashMap<String, Int>()
        for (e in clickstream(200_000, 7)) { hitters.add(e.page); exact.merge(e.page, 1, Int::plus) }
        val truth = exact.entries.sortedByDescending { it.value }.take(10).map { it.key }.toSet()
        assertEquals(truth, hitters.top().map { it.first }.toSet())
        assertTrue(hitters.top().all { (page, est) -> est >= exact.getValue(page) })
    }

    @Test fun `the heap never holds more than k keys`() {
        val hitters = HeavyHitters(5)
        for ((i, e) in clickstream(20_000, 9).withIndex()) {
            hitters.add(e.page)
            assertTrue(hitters.heapSize <= 5, "after event $i")
        }
    }
}
