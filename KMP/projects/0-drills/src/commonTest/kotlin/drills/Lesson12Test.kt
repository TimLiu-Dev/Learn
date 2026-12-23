package drills

import drills.Route.*
import kotlin.test.*

class Lesson12Test {
    private fun check(url: String, vararg expected: Route) = assertEquals(expected.toList(), backStackFor(url), url)

    @Test fun note_link() = check("https://fieldnotes.dev/notes/42", Home, Note("42"))
    @Test fun edit_link_keeps_the_note_underneath() =
        check("https://fieldnotes.dev/notes/42/edit", Home, Note("42"), EditNote("42"))
    @Test fun custom_scheme() = check("fieldnotes://notes/a-1_b", Home, Note("a-1_b"))
    @Test fun ignores_noise() {
        check("https://fieldnotes.dev/notes/42/?utm=mail#top", Home, Note("42"))
        check("https://fieldnotes.dev/notes/42#top", Home, Note("42"))
    }
    @Test fun unknown_paths_go_home() {
        check("https://fieldnotes.dev/", Home)
        check("https://fieldnotes.dev/billing/42", Home)
        check("https://fieldnotes.dev/notes/42/delete", Home)
        check("https://fieldnotes.dev/notes", Home)
    }
    @Test fun rejects_untrusted_input() {
        check("https://fieldnotes.dev.evil.com/notes/42", Home)
        check("http://fieldnotes.dev/notes/42", Home)
        check("https://fieldnotes.dev/notes/..%2Fadmin", Home)
        check("", Home)
    }
}
