package runner

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventsTest {
    private var now = 0L
    private val buffer = ByteArrayOutputStream()
    private val events = Events(PrintStream(buffer, true)) { now }
    private fun lines() = buffer.toString().lines().filter { it.isNotEmpty() }

    @Test
    fun `prints milliseconds since creation with at least four digits`() {
        now = 7_400_000
        events.emit("queued a")
        now = 12_345_000_000
        events.emit("queued b")
        assertEquals(listOf("t=0007 queued a", "t=12345 queued b"), lines())
    }

    @Test
    fun `no attempt starts after shutdown`() {
        assertTrue(events.startAttempt("a", 1))
        assertTrue(events.beginShutdown())
        assertFalse(events.startAttempt("b", 1))
        assertFalse(events.beginShutdown(), "shutdown is printed once")
        assertEquals(listOf("t=0000 start a attempt=1", "t=0000 shutdown"), lines())
    }

    @Test
    fun `nothing can follow the summary`() {
        events.summary("summary total=0")
        assertFalse(events.beginShutdown())
        assertEquals(listOf("t=0000 summary total=0"), lines())
    }
}
