package drills

/**
 * Parse a feed of events without letting one surprise break the app.
 *
 *  [{"type":"note_added","id":"1","title":"Leak"},
 *   {"type":"note_done","id":"1"},
 *   {"type":"something_new","x":1}]
 *
 *  - Unknown JSON fields are ignored.
 *  - A missing title becomes "Untitled".
 *  - An unknown type becomes FeedEvent.Unknown.
 *  - A known type that is malformed (no id) is dropped; the rest of the feed survives.
 */
sealed interface FeedEvent {
    data class NoteAdded(val id: String, val title: String = "Untitled") : FeedEvent
    data class NoteDone(val id: String) : FeedEvent
    data object Unknown : FeedEvent
}

fun parseFeed(json: String): List<FeedEvent> = TODO("Lesson 17")
