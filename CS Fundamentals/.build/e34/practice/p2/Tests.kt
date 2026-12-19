import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class ThreeSatToIsTest {
    private fun satisfies(clauses: List<IntArray>, value: BooleanArray) = clauses.all { c -> c.any { (it > 0) == value[Math.abs(it)] } }
    private fun sat(clauses: List<IntArray>, vars: Int) = (0 until (1 shl vars)).any { m ->
        satisfies(clauses, BooleanArray(vars + 1) { v -> v > 0 && m shr (v - 1) and 1 == 1 }) }
    private fun independentSetOfSize(adj: Array<BooleanArray>, k: Int): Set<Int>? {
        for (m in 0 until (1 shl adj.size)) {
            if (Integer.bitCount(m) != k) continue
            val s = adj.indices.filter { m shr it and 1 == 1 }
            if (s.all { u -> s.all { v -> !adj[u][v] } }) return s.toSet()
        }
        return null
    }

    @Test fun `one clause is a triangle`() {
        val g = reduce(listOf(intArrayOf(1, -2, 3)))
        assertEquals("edges among 3 vertices", 3, g.sumOf { row -> row.count { it } } / 2)
        assertTrue("0-1 joined", g[0][1] && g[1][0])
    }

    @Test fun `opposite literals are joined across clauses`() {
        val g = reduce(listOf(intArrayOf(1, 2, 3), intArrayOf(-1, -2, 4)))
        assertTrue("x1 (vertex 0) and not x1 (vertex 3)", g[0][3] && g[3][0])
        assertTrue("x2 (vertex 1) and not x2 (vertex 4)", g[1][4])
        assertEquals("x3 and x4 are unrelated", false, g[2][5])
        assertEquals("6 triangle edges + 2 conflict edges", 8, g.sumOf { row -> row.count { it } } / 2)
    }

    @Test fun `an unsatisfiable formula has no independent set of size m`() {
        val f = listOf(intArrayOf(1, 2, 2), intArrayOf(-1, -1, -1), intArrayOf(-2, -2, -2))
        assertEquals("the formula is unsatisfiable", null, independentSetOfSize(reduce(f), 3))
    }

    @Test fun `yes and no agree with brute force, and solutions map back`() {
        val rnd = Random(4)
        repeat(150) { t ->
            val f = List(4) { IntArray(3) { (1 + rnd.nextInt(3)) * (if (rnd.nextBoolean()) 1 else -1) } }
            val found = independentSetOfSize(reduce(f), f.size)
            assertEquals("formula $t: ${f.map { it.toList() }}", sat(f, 3), found != null)
            if (found != null) assertTrue("formula $t: mapped-back assignment", satisfies(f, assignmentFrom(f, found, 3)))
        }
    }
}
