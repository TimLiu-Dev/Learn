import org.junit.Assert.assertEquals
import org.junit.Test

class CheckerTest {
    private fun log(vararg e: String) = e.map { val (t, c) = it.split(":"); Entry(t.toInt(), c) }

    @Test fun `identical logs and a plain prefix match`() {
        assertEquals(true, logsMatch(log("1:a", "1:b", "2:c"), log("1:a", "1:b", "2:c")))
        assertEquals(true, logsMatch(log("1:a", "1:b", "2:c"), log("1:a")))
    }

    @Test fun `logs that differ only after their last common term still match`() {
        assertEquals("Figure 7 (f) vs the leader: they share index 3, term 1", true,
            logsMatch(log("1:a", "1:b", "1:c", "4:d"), log("1:a", "1:b", "1:c", "2:x", "3:y")))
    }

    @Test fun `same index and term at 3 but different entries before it is a violation`() {
        assertEquals(false, logsMatch(log("1:a", "1:b", "2:c"), log("1:a", "1:z", "2:c")))
    }

    @Test fun `same index and term but a different command is a violation`() {
        assertEquals(false, logsMatch(log("1:a", "2:b"), log("1:a", "2:q")))
    }

    @Test fun `state machine safety finds the first index where two nodes disagree`() {
        assertEquals(null, firstUnsafeIndex(listOf(listOf("x=1", "x=2"), listOf("x=1"), emptyList())))
        assertEquals("Figure 8 (d) with the unsafe rule", 2,
            firstUnsafeIndex(listOf(listOf("x=1", "x=2"), listOf("x=1", "x=3", "x=5"), listOf("x=1", "x=3"))))
    }
}
