package drills

import kotlin.test.*

class Lesson17Test {
    @Test fun parses_known_events() = assertEquals(
        listOf(FeedEvent.NoteAdded("1", "Leak"), FeedEvent.NoteDone("1")),
        parseFeed("""[{"type":"note_added","id":"1","title":"Leak"},{"type":"note_done","id":"1"}]"""),
    )
    @Test fun ignores_new_fields_and_fills_defaults() = assertEquals(
        listOf(FeedEvent.NoteAdded("1", "Untitled")),
        parseFeed("""[{"type":"note_added","id":"1","colour":"red"}]"""),
    )
    @Test fun unknown_type_is_kept_as_unknown() = assertEquals(
        listOf(FeedEvent.Unknown, FeedEvent.NoteDone("2")),
        parseFeed("""[{"type":"something_new","x":1},{"type":"note_done","id":"2"}]"""),
    )
    @Test fun malformed_event_does_not_break_the_feed() = assertEquals(
        listOf(FeedEvent.NoteDone("3")),
        parseFeed("""[{"type":"note_added"},{"type":"note_done","id":"3"}]"""),
    )
}
