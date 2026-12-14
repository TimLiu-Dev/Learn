data class Event(val type: String, val data: String)

fun parseSse(body: String): List<Event> {
    TODO("go line by line; keep a type and a data buffer; a blank line dispatches")
}

fun text(events: List<Event>): String {
    TODO("join the data of the delta events")
}
