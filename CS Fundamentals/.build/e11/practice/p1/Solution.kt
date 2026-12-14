data class Event(val type: String, val data: String)

fun parseSse(body: String): List<Event> {
    val events = mutableListOf<Event>()
    var type = ""
    val data = StringBuilder()
    for (line in body.split("\n")) {
        when {
            line.isEmpty() -> {                                   // blank line: dispatch
                if (data.isNotEmpty()) events += Event(type.ifEmpty { "message" }, data.removeSuffix("\n").toString())
                type = ""
                data.clear()
            }
            line.startsWith(":") -> {}                            // comment, e.g. a keep-alive
            else -> {
                val field = line.substringBefore(":")
                val value = line.substringAfter(":", "").removePrefix(" ")   // one space only
                when (field) {
                    "event" -> type = value
                    "data" -> data.append(value).append("\n")
                }
            }
        }
    }
    return events                                                 // anything still buffered is discarded
}

fun text(events: List<Event>): String = events.filter { it.type == "delta" }.joinToString("") { it.data }
