import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class ReductionTest {
    private fun graph(n: Int, rnd: Random): Array<BooleanArray> {
        val adj = Array(n) { BooleanArray(n) }
        for (u in 0 until n) for (v in u + 1 until n) if (rnd.nextInt(10) < 4) { adj[u][v] = true; adj[v][u] = true }
        return adj
    }
    private fun subsets(n: Int) = (0 until (1 shl n)).map { m -> (0 until n).filter { m shr it and 1 == 1 }.toSet() }
    private fun independent(adj: Array<BooleanArray>, s: Set<Int>) = s.all { u -> s.all { v -> !adj[u][v] } }
    private fun clique(adj: Array<BooleanArray>, s: Set<Int>) = s.all { u -> s.all { v -> u == v || adj[u][v] } }
    private fun cover(adj: Array<BooleanArray>, s: Set<Int>) =
        adj.indices.all { u -> adj.indices.all { v -> !adj[u][v] || u in s || v in s } }

    @Test fun `the complement is a simple graph`() {
        val g = graph(6, Random(1))
        val c = complement(g)
        for (u in 0 until 6) {
            assertFalse("vertex $u must not be its own neighbour", c[u][u])
            for (v in 0 until 6) if (u != v) {
                assertEquals("edge $u-$v must be flipped", !g[u][v], c[u][v])
                assertEquals("edge $u-$v must be symmetric", c[u][v], c[v][u])
            }
        }
    }

    @Test fun `yes stays yes and no stays no, for every k`() {
        val rnd = Random(2)
        repeat(100) { t ->
            val n = 7
            val g = graph(n, rnd)
            val all = subsets(n)
            for (k in 0..n) {
                val hasIs = all.any { it.size >= k && independent(g, it) }
                val hasVc = all.any { it.size <= isToVertexCover(n, k) && cover(g, it) }
                val hasClique = all.any { it.size >= k && clique(complement(g), it) }
                assertEquals("graph $t, k = $k: vertex cover answer", hasIs, hasVc)
                assertEquals("graph $t, k = $k: clique answer", hasIs, hasClique)
            }
        }
    }

    @Test fun `a cover maps back to an independent set`() {
        val rnd = Random(3)
        repeat(100) {
            val g = graph(7, rnd)
            val smallest = subsets(7).filter { cover(g, it) }.minBy { it.size }
            val s = independentFromCover(7, smallest)
            assertTrue("$s from cover $smallest", independent(g, s))
            assertEquals(7 - smallest.size, s.size)
        }
    }
}
