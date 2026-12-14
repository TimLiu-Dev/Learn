import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShrinkTest {
    @Test fun `candidates remove first, then make values smaller`() {
        assertEquals(listOf(listOf(4), listOf(3), listOf(0, 4), listOf(1, 4), listOf(2, 4), listOf(3, 0), listOf(3, 2), listOf(3, 3)),
            candidates(listOf(3, 4)))
    }

    @Test fun `two conditions shrink together`() {
        val bigAndPair = { xs: List<Int> -> xs.size >= 2 && xs.any { it >= 5 } }
        assertEquals("one value at the threshold, the other as simple as possible", listOf(0, 5), shrink(listOf(9, 1, 7), bigAndPair))
    }

    @Test fun `a size property shrinks to the shortest, simplest list`() {
        assertEquals(listOf(0, 0, 0), shrink(listOf(8, 1, 6, 2, 9), { it.size >= 3 }))
    }

    @Test fun `a threshold is found exactly`() {
        assertEquals("v - 1 lets it walk down to the boundary", listOf(101), shrink(listOf(7, 250, 3), { xs -> xs.any { it > 100 } }))
    }

    @Test fun `the result still fails and nothing smaller does`() {
        val sumAtLeast10 = { xs: List<Int> -> xs.sum() >= 10 }
        val r = shrink(listOf(3, 8, 1, 7), sumAtLeast10)
        assertTrue("result $r must still fail", sumAtLeast10(r))
        assertTrue("no candidate of $r may fail", candidates(r).none(sumAtLeast10))
    }
}
