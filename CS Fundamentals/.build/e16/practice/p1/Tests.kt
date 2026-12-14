import org.junit.Assert.assertEquals
import org.junit.Test

class RoundRobinTest {
    @Test fun `three equal jobs take turns one tick at a time`() {
        val r = roundRobin(listOf(5, 5, 5), quantum = 1)
        assertEquals("response", listOf(0, 1, 2), r.response)
        assertEquals("turnaround", listOf(13, 14, 15), r.turnaround)
    }

    @Test fun `OSTEP homework question 3`() {
        val r = roundRobin(listOf(100, 200, 300), quantum = 1)
        assertEquals("response", listOf(0, 1, 2), r.response)
        assertEquals("turnaround", listOf(298, 499, 600), r.turnaround)
    }

    @Test fun `a quantum longer than every job is just FIFO`() {
        val r = roundRobin(listOf(4, 1, 2), quantum = 10)
        assertEquals("response", listOf(0, 4, 5), r.response)
        assertEquals("turnaround", listOf(4, 5, 7), r.turnaround)
    }

    @Test fun `a job that finishes mid-slice gives the CPU back early`() {
        val r = roundRobin(listOf(3, 1), quantum = 2)
        assertEquals("response", listOf(0, 2), r.response)
        assertEquals("turnaround", listOf(4, 3), r.turnaround)
    }

    @Test fun `a single job runs straight through`() {
        assertEquals(RrResult(listOf(0), listOf(7)), roundRobin(listOf(7), quantum = 3))
    }
}
