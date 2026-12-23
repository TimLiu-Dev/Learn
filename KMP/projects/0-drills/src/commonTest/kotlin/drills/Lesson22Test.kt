package drills

import kotlin.test.*

class Lesson22Test {
    private val base = NoteFields("Pump", "Check seal", false)

    @Test fun no_changes() = assertEquals(Merge(base, emptySet()), merge(base, base, base))
    @Test fun keeps_a_local_only_edit() =
        assertEquals(Merge(base.copy(title = "Pump 7"), emptySet()), merge(base, base.copy(title = "Pump 7"), base))
    @Test fun keeps_a_remote_only_edit() =
        assertEquals(Merge(base.copy(done = true), emptySet()), merge(base, base, base.copy(done = true)))
    @Test fun combines_edits_to_different_fields() = assertEquals(
        Merge(NoteFields("Pump 7", "Check seal", true), emptySet()),
        merge(base, base.copy(title = "Pump 7"), base.copy(done = true)),
    )
    @Test fun same_edit_is_not_a_conflict() {
        val both = base.copy(body = "Replaced")
        assertEquals(Merge(both, emptySet()), merge(base, both, both))
    }
    @Test fun real_conflict_takes_remote_and_reports_it() = assertEquals(
        Merge(base.copy(body = "Server text", title = "Mine"), setOf("body")),
        merge(base, base.copy(body = "My text", title = "Mine"), base.copy(body = "Server text")),
    )
}
