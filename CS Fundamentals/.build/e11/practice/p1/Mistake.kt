data class Event(val type: String, val data: String)

fun parseSse(body: String): List<Event> {
    val events = mutableListOf<Event>()
    var type = ""
    val data = StringBuilder()
    fun dispatch() {
        if (data.isNotEmpty()) events += Event(type.ifEmpty { "message" }, data.removeSuffix("\n").toString())
        type = ""
        data.clear()
    }
    for (line in body.split("\n")) {
        when {
            line.isEmpty() -> dispatch()
            line.startsWith(":") -> {}
            else -> {
                val field = line.substringBefore(":")
                val value = line.substringAfter(":", "").removePrefix(" ")
                when (field) {
                    "event" -> type = value
                    "data" -> data.append(value).append("\n")
                }
            }
        }
    }
    dispatch()                                                    // "don't lose the last one": but it was cut off
    return events
}

fun text(events: List<Event>): String = events.filter { it.type == "delta" }.joinToString("") { it.data }
