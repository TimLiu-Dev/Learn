package chat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutboxTest {
    @Test
    fun `offer refuses when full instead of blocking`() {
        val box = Outbox(2)
        assertTrue(box.offer("a"))
        assertTrue(box.offer("b"))
        assertFalse(box.offer("c"))
    }

    @Test
    fun `close for a slow consumer drops the backlog and keeps the final frame`() {
        val box = Outbox(2)
        box.offer("a")
        box.offer("b")
        assertTrue(box.close("ERR 503 slow_consumer", dropQueued = true))
        assertFalse(box.close("again", dropQueued = false), "only the first close counts")
        assertTrue(box.offer("late"), "dropped quietly after close")
        assertEquals("ERR 503 slow_consumer", box.take())
        assertNull(box.take())
    }

    @Test
    fun `a graceful close delivers what's queued first`() {
        val box = Outbox(1)
        box.offer("MSG r a hi")
        box.close("OK", dropQueued = false)
        assertEquals(listOf("MSG r a hi", "OK"), listOf(box.take(), box.take()))
    }
}
