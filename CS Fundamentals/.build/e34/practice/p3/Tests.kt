import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class DpllTest {
    private fun bruteForce(clauses: List<List<Int>>, vars: Int) = (0 until (1 shl vars)).any { m ->
        clauses.all { c -> c.any { l -> (l > 0) == (m shr (Math.abs(l) - 1) and 1 == 1) } } }

    @Test fun `simple cases`() {
        assertEquals(emptyList<Int>(), dpll(emptyList()))
        assertNull("an empty clause can't be satisfied", dpll(listOf(emptyList())))
        assertNull("x and not x", dpll(listOf(listOf(1), listOf(-1))))
    }

    @Test fun `unit clauses are forced`() {
        val chain = listOf(listOf(-1, 2), listOf(-2, 3), listOf(-3, 4), listOf(1))
        assertEquals("x1 forces x2, then x3, then x4", listOf(1, 2, 3, 4), dpll(chain))
    }

    @Test fun `it backtracks when the first guess fails`() {
        // Setting x1 true leads to a contradiction; only x1 false works.
        val f = listOf(listOf(1, 2), listOf(-1, 3), listOf(-1, -3), listOf(-2, 4))
        val result = dpll(f)
        assertNotNull("satisfiable with x1 false", result)
        assertTrue("x1 must be false in $result", 1 !in result!!)
    }

    @Test fun `agrees with brute force, and its answers satisfy the formula`() {
        val rnd = Random(5)
        repeat(300) { t ->
            val f = List(14) { List(3) { (1 + rnd.nextInt(6)) * (if (rnd.nextBoolean()) 1 else -1) } }
            val result = dpll(f)
            assertEquals("formula $t: $f", bruteForce(f, 6), result != null)
            if (result != null) {
                val t2 = result.toSet()
                assertTrue("formula $t: no literal and its negation", t2.none { -it in t2 })
                assertTrue("formula $t: every clause needs a literal from $result", f.all { c -> c.any { it in t2 } })
            }
        }
    }
}
