import org.junit.Assert.assertEquals
import org.junit.Test

class GuardTest {
    private val allowed = setOf("library.example")

    @Test fun `a link to an allowed host stays`() {
        val s = "See [the catalogue](https://library.example/search?q=dune)."
        assertEquals(s, guard(s, allowed))
    }

    @Test fun `an image to another host is removed`() {
        assertEquals("Wednesdays. [link removed]", guard("Wednesdays. ![ok](https://evil.example/p.png?d=ada)", allowed))
    }

    @Test fun `a URL without a host is removed`() {
        assertEquals("Write to [link removed]", guard("Write to [us](mailto:desk@library.example)", allowed))
    }

    @Test fun `the host must match exactly, not just appear in the URL`() {
        val s = "[a](https://library.example.evil.example/x) [b](https://evil.example/?next=library.example)"
        assertEquals("[link removed] [link removed]", guard(s, allowed))
    }

    @Test fun `citations to chunks we never sent are flagged`() {
        assertEquals(listOf("fees#9"), badCitations("10 books [loans#1], no fees [fees#9]", listOf("loans#1", "fees#1")))
    }

    @Test fun `image alt text is not a citation`() {
        assertEquals(emptyList<String>(), badCitations("![loans#2](https://x.example/a.png) [loans#1]", listOf("loans#1")))
    }
}
