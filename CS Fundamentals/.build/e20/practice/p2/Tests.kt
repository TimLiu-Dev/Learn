import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class HashJoinTest {
    private fun rows(prefix: String, vararg keys: Int?) = keys.mapIndexed { i, k -> Row(k, "$prefix$i") }
    private fun nestedLoop(left: List<Row>, right: List<Row>) =
        left.flatMap { l -> right.filter { r -> l.key != null && l.key == r.key }.map { l.tag to it.tag } }

    @Test fun `build groups every row under its key`() {
        val t = build(rows("r", 1, 2, 1, 3))
        assertEquals(listOf("r0", "r2"), t[1]?.map { it.tag })
        assertEquals("keys in the table", setOf(1, 2, 3), t.keys)
    }

    @Test fun `duplicate keys on both sides give every combination`() {
        val got = hashJoin(rows("a", 7, 7), rows("b", 7, 7, 8)).sortedBy { it.toString() }
        assertEquals(listOf("a0" to "b0", "a0" to "b1", "a1" to "b0", "a1" to "b1"), got)
    }

    @Test fun `a null key never matches, not even another null`() {
        assertEquals(emptyList<Pair<String, String>>(), hashJoin(rows("a", null, 1), rows("b", null, 2)))
        assertEquals("build should not store null keys", setOf(5), build(rows("r", null, 5)).keys)
    }

    @Test fun `it builds on the smaller input and keeps left-right order`() {
        buildSizes.clear()
        val got = hashJoin(rows("big", 1, 2, 3, 4, 5), rows("small", 2, 4))
        assertEquals("sizes passed to build", listOf(2), buildSizes)
        assertEquals(listOf("big1" to "small0", "big3" to "small1"), got.sortedBy { it.toString() })
    }

    @Test fun `same answer as a nested loop on random data`() {
        val rnd = Random(15445)
        repeat(20) {
            val l = List(rnd.nextInt(0, 30)) { i -> Row(if (rnd.nextInt(10) == 0) null else rnd.nextInt(8), "l$i") }
            val r = List(rnd.nextInt(0, 30)) { i -> Row(if (rnd.nextInt(10) == 0) null else rnd.nextInt(8), "r$i") }
            assertEquals(nestedLoop(l, r).sortedBy { it.toString() }, hashJoin(l, r).sortedBy { it.toString() })
        }
    }
}
