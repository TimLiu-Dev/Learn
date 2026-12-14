import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AnalyzerTest {
    @Test fun `normalize folds compatibility characters, case and accents`() {
        assertEquals("cafe fine fox", normalize("Café ﬁne ＦＯＸ"))
    }

    @Test fun `normalize ignores a Turkish default locale`() {
        val saved = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        try { assertEquals("title", normalize("TITLE")) } finally { Locale.setDefault(saved) }
    }

    @Test fun `plurals are stripped, short words and ss words kept`() {
        assertEquals(listOf("berry", "die", "glass", "king", "bus", "cat"),
            listOf("berries", "dies", "glass", "kings", "bus", "cats").map(::stem))
    }

    @Test fun `ing goes only when a real stem is left`() {
        assertEquals(listOf("jump", "sing", "sing", "thing", "bring"),
            listOf("jumping", "singing", "sing", "thing", "bring").map(::stem))
    }

    @Test fun `analyze runs the whole chain and drops stop words`() {
        assertEquals(listOf("king", "berry", "sing", "fish"), analyze("The Kings’ Berries and the SINGING ﬁsh!"))
    }

    @Test fun `a query and a document meet in the middle`() {
        assertEquals(setOf("cat", "jump"), analyze("Jumping CATS").toSet())
        assertEquals(setOf("cat", "jump"), analyze("the cat is jumping").toSet())
    }
}
