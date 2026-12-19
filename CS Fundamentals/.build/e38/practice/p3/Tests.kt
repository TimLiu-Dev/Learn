import org.junit.Assert.*
import org.junit.Test

class IlpTest {
    private fun chain(n: Int) = List(n) { Op("s", listOf("s", "a$it"), 3) }                  // s += a[i]
    private fun fourChains(n: Int) = List(n) { Op("s${it % 4}", listOf("s${it % 4}", "a$it"), 3) } +
        listOf(Op("t0", listOf("s0", "s1"), 3), Op("t1", listOf("s2", "s3"), 3), Op("s", listOf("t0", "t1"), 3))

    @Test fun `one accumulator is one long chain`() {
        assertEquals("8 adds of 3 cycles, each waiting for the last", 24, dataflowCycles(chain(8)))
        assertEquals(24, inOrderCycles(chain(8)))
    }

    @Test fun `four accumulators shorten the critical path`() {
        assertEquals("2 adds per chain, then 2 levels to combine", 12, dataflowCycles(fourChains(8)))
    }

    @Test fun `in order, the issue rate limits the overlap`() {
        assertEquals("the combining adds wait for the last chains", 16, inOrderCycles(fourChains(8)))
    }

    @Test fun `independent ops overlap fully in dataflow`() {
        val prog = listOf(Op("a", emptyList(), 4), Op("b", emptyList(), 4), Op("c", emptyList(), 1))
        assertEquals(4, dataflowCycles(prog))
        assertEquals("one start per cycle: b starts at 1, finishes at 5", 5, inOrderCycles(prog))
    }
}
