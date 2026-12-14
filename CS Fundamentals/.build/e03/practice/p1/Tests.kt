import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrongComponentsTest {
    // The oracle: u and v share a component exactly when each reaches the other.
    private fun reaches(n: Int, edges: List<Pair<Int, Int>>): Array<BooleanArray> {
        val r = Array(n) { BooleanArray(n) }
        for (s in 0 until n) {
            val stack = ArrayDeque(listOf(s)); r[s][s] = true
            while (stack.isNotEmpty()) {
                val u = stack.removeLast()
                for ((a, b) in edges) if (a == u && !r[s][b]) { r[s][b] = true; stack.addLast(b) }
            }
        }
        return r
    }

    @Test fun `a three-cycle is one component`() {
        assertEquals(listOf(0, 0, 0), strongComponents(3, listOf(0 to 1, 1 to 2, 2 to 0)).toList())
    }

    @Test fun `a chain is all singletons, numbered sinks first`() {
        assertEquals("0 -> 1 -> 2: vertex 2 is the sink", listOf(2, 1, 0), strongComponents(3, listOf(0 to 1, 1 to 2)).toList())
    }

    @Test fun `two cycles joined by one edge`() {
        val id = strongComponents(4, listOf(0 to 1, 1 to 0, 2 to 3, 3 to 2, 1 to 2)).toList()
        assertEquals("expected {0,1} then {2,3}, sinks first", listOf(1, 1, 0, 0), id)
    }

    @Test fun `a vertex with no edges is its own component`() {
        assertEquals(listOf(1, 1, 0), strongComponents(3, listOf(0 to 1, 1 to 0)).toList())
    }

    @Test fun `agrees with the reachability oracle on 200 random graphs`() {
        val rnd = Random(3)
        repeat(200) { t ->
            val n = 1 + rnd.nextInt(7)
            val edges = List(rnd.nextInt(12)) { rnd.nextInt(n) to rnd.nextInt(n) }
            val id = strongComponents(n, edges)
            val r = reaches(n, edges)
            for (u in 0 until n) for (v in 0 until n)
                assertEquals("graph $t $edges: $u and $v", r[u][v] && r[v][u], id[u] == id[v])
            for ((u, v) in edges) assertTrue("graph $t: edge $u -> $v but ids ${id.toList()}", id[u] >= id[v])
            assertEquals("graph $t: ids must be 0 until k", (0..id.max()).toSet(), id.toSet())
        }
    }
}
