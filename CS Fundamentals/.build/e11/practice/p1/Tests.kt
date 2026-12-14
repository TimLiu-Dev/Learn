import org.junit.Assert.assertEquals
import org.junit.Test

class SseTest {
    @Test fun `an event without a type is a message`() {
        assertEquals(listOf(Event("message", "hi")), parseSse("data: hi\n\n"))
    }

    @Test fun `deltas join into the answer`() {
        val body = "event: delta\ndata: Hel\n\nevent: delta\ndata: lo\n\nevent: done\ndata: 2 tokens\n\n"
        val events = parseSse(body)
        assertEquals(listOf("delta", "delta", "done"), events.map { it.type })
        assertEquals("Hello", text(events))
    }

    @Test fun `comments are skipped and only one space is dropped`() {
        assertEquals(listOf(Event("message", " x")), parseSse(": keep-alive\ndata:  x\n\n"))
    }

    @Test fun `several data lines make one multi-line event`() {
        assertEquals(listOf(Event("message", "a\nb")), parseSse("data: a\ndata: b\n\n"))
    }

    @Test fun `an event with no data is not dispatched`() {
        assertEquals(emptyList<Event>(), parseSse("event: ping\n\n"))
    }

    @Test fun `an event cut off before its blank line is discarded`() {
        assertEquals("the stream ended mid-event", listOf(Event("delta", "Hel")),
            parseSse("event: delta\ndata: Hel\n\nevent: delta\ndata: lo"))
    }
}
