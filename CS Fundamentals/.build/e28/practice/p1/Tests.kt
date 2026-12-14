import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpanRulesTest {
    @Test fun `setting UNSET is ignored`() {
        val s = Span()
        s.setStatus(Status.ERROR, "timeout")
        s.setStatus(Status.UNSET)
        assertEquals(Status.ERROR, s.status)
        assertEquals("timeout", s.description)
    }

    @Test fun `OK is final`() {
        val s = Span()
        s.setStatus(Status.OK)
        s.setStatus(Status.ERROR, "late failure")
        assertEquals(Status.OK, s.status)
        assertNull("no description with OK", s.description)
    }

    @Test fun `a description is kept only with ERROR`() {
        val s = Span()
        s.setStatus(Status.OK, "all good")
        assertNull(s.description)
    }

    @Test fun `nothing changes after end`() {
        val s = Span()
        s.setAttribute("http.response.status_code", 200)
        s.end()
        s.setAttribute("late", true)
        s.setAttribute("http.response.status_code", 500)
        s.setStatus(Status.ERROR, "too late")
        assertEquals(mapOf<String, Any>("http.response.status_code" to 200), s.attributes)
        assertEquals(Status.UNSET, s.status)
    }

    @Test fun `new keys beyond the limit are dropped and counted`() {
        val s = Span(attributeLimit = 2)
        s.setAttribute("a", 1); s.setAttribute("b", 2); s.setAttribute("c", 3); s.setAttribute("d", 4)
        assertEquals(listOf("a", "b"), s.attributes.keys.toList())
        assertEquals(2, s.dropped)
    }

    @Test fun `overwriting an existing key is allowed at the limit`() {
        val s = Span(attributeLimit = 2)
        s.setAttribute("a", 1); s.setAttribute("b", 2)
        s.setAttribute("a", 10)
        assertEquals("a was updated", 10, s.attributes["a"])
        assertEquals("an update isn't a drop", 0, s.dropped)
    }
}
