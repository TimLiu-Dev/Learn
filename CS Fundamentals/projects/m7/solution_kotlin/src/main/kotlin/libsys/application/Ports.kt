package libsys.application

/** One non-blank, non-comment input line: where it was, its raw text, and its fields. */
data class Event(val lineNumber: Int, val raw: String, val fields: List<String>)

/** Driven port: where events come from (a file today; a queue tomorrow). */
fun interface EventSource {
    fun forEach(handler: (Event) -> Unit)
}

/** Driven port: where report lines go. */
fun interface Output {
    fun line(text: String)
}
