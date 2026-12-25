package ondevice

import kotlin.test.Test
import kotlin.test.assertEquals

class EvaluationTest {
    @Test fun `recall counts only the first k results`() {
        val results = listOf(listOf("a", "b", "c"), listOf("x", "y", "z"))
        assertEquals(0.5, recallAtK(results, listOf("a", "z"), k = 2))
        assertEquals(1.0, recallAtK(results, listOf("a", "z"), k = 3))
    }

    @Test fun `word error rate`() {
        assertEquals(0.0, wordErrorRate("Call the doctor", "call the doctor"))
        assertEquals(0.0, wordErrorRate("call anna at five", "Call Anna, at five."))
        assertEquals(0.5, wordErrorRate("don't stop", "dont stop"))
        assertEquals(0.25, wordErrorRate("take two red pills", "take ten red pills"))
        assertEquals(0.5, wordErrorRate("hello world", "hello"))
        assertEquals(2.0, wordErrorRate("stop", "please stop now"))
    }

    @Test fun `small test sets give wide intervals`() {
        val small = passRateInterval(9, 10)
        assertEquals(0.596, small.start, 0.001)
        assertEquals(0.982, small.endInclusive, 0.001)
        val large = passRateInterval(900, 1000)
        assertEquals(0.880, large.start, 0.001)
        assertEquals(0.917, large.endInclusive, 0.001)
    }
}
