import org.junit.Assert.assertEquals
import org.junit.Test

class StranglerRouterTest {
    private val calls = mutableListOf<String>()
    private val legacy = Handler { f, i -> calls += "legacy $f"; if (f == "search") i.uppercase() else "old $f" }
    private val modern = Handler { f, i -> calls += "modern $f"; if (f == "search") i.uppercase() + "!" else "new $f" }
    private val router = StranglerRouter(legacy, modern)

    @Test fun `everything goes to legacy at first`() {
        assertEquals("old lend", router.handle("lend", "C-1"))
        assertEquals(listOf("legacy lend"), calls)
    }

    @Test fun `a migrated feature goes to modern only`() {
        router.migrate("lend")
        assertEquals("new lend", router.handle("lend", "C-1"))
        assertEquals("old fees", router.handle("fees", "ada"))
        assertEquals("legacy must not run for lend", listOf("modern lend", "legacy fees"), calls)
    }

    @Test fun `shadowing answers with legacy and records the difference`() {
        router.shadow("search")
        assertEquals("KINDRED", router.handle("search", "kindred"))
        assertEquals(listOf("legacy search", "modern search"), calls)
        assertEquals(listOf("search(kindred): legacy=KINDRED modern=KINDRED!"), router.mismatches)
    }

    @Test fun `matching answers record nothing`() {
        val sameEverywhere = StranglerRouter(legacy, legacy).apply { shadow("lend") }
        sameEverywhere.handle("lend", "C-1")
        assertEquals(emptyList<String>(), sameEverywhere.mismatches)
    }

    @Test fun `migrating ends the shadowing`() {
        router.shadow("search")
        router.migrate("search")
        assertEquals("KINDRED!", router.handle("search", "kindred"))
        assertEquals(listOf("modern search"), calls)
        assertEquals(emptyList<String>(), router.mismatches)
    }
}
