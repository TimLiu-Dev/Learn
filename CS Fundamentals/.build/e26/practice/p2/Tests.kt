import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IdempotentLogTest {
    @Test fun `messages in order are written`() {
        val log = IdempotentLog()
        assertEquals("OK", log.append(1, 0, "a"))
        assertEquals("OK", log.append(1, 1, "b"))
        assertEquals(listOf("a", "b"), log.records)
    }

    @Test fun `a retry is acknowledged but not written again`() {
        val log = IdempotentLog()
        log.append(1, 0, "a"); log.append(1, 1, "b")
        assertEquals("DUPLICATE", log.append(1, 1, "b"))
        assertEquals("DUPLICATE", log.append(1, 0, "a"))
        assertEquals(listOf("a", "b"), log.records)
    }

    @Test fun `the same value twice is two real messages`() {
        val log = IdempotentLog()
        assertEquals("OK", log.append(1, 0, "+1"))
        assertEquals("OK", log.append(1, 1, "+1"))
        assertEquals("two clicks, both counted", listOf("+1", "+1"), log.records)
    }

    @Test fun `each producer has its own sequence`() {
        val log = IdempotentLog()
        assertEquals("OK", log.append(1, 0, "a"))
        assertEquals("OK", log.append(2, 0, "x"))
        assertEquals("OK", log.append(2, 1, "y"))
        assertEquals("OK", log.append(1, 1, "b"))
        assertEquals(listOf("a", "x", "y", "b"), log.records)
    }

    @Test fun `a gap in the sequence is an error`() {
        val log = IdempotentLog()
        log.append(1, 0, "a")
        assertThrows(IllegalStateException::class.java) { log.append(1, 2, "c") }
        assertThrows(IllegalStateException::class.java) { log.append(5, 1, "first message must be 0") }
        assertEquals(listOf("a"), log.records)
    }
}
