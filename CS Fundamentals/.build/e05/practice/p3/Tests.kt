import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountMinTest {
    // 20,000 events over about 2,000 keys, skewed: low numbers are far more common.
    private fun stream(): List<String> {
        val rnd = Random(5)
        return List(20_000) { "k" + Math.floor(2000 * Math.pow(rnd.nextDouble(), 3.0)).toInt() }
    }

    @Test fun `an empty sketch estimates 0`() {
        assertEquals(0, CountMin(0.01, 0.01).estimate("anything"))
    }

    @Test fun `a lone key is counted exactly`() {
        val cm = CountMin(0.01, 0.01)
        repeat(5) { cm.add("x") }
        assertEquals(5, cm.estimate("x"))
    }

    @Test fun `never underestimates`() {
        val cm = CountMin(0.01, 0.01)
        val exact = HashMap<String, Int>()
        for (k in stream()) { cm.add(k); exact.merge(k, 1, Int::plus) }
        for ((k, c) in exact) assertTrue("$k: exact $c, estimate ${cm.estimate(k)}", cm.estimate(k) >= c)
    }

    @Test fun `over by more than epsilon n for at most delta of the keys`() {
        val cm = CountMin(0.01, 0.01)
        val exact = HashMap<String, Int>()
        for (k in stream()) { cm.add(k); exact.merge(k, 1, Int::plus) }
        val over = exact.count { (k, c) -> cm.estimate(k) - c > 0.01 * 20_000 }
        assertTrue("$over of ${exact.size} keys are over by more than 200", over <= 0.01 * exact.size)
    }
}
