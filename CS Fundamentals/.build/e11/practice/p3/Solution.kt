import java.net.URI

val LINK = Regex("""!?\[([^\]]*)]\(([^)\s]+)\)""")      // group 2 is the URL
val CITE = Regex("""(?<!!)\[([a-z]+#\d+)]""")           // group 1 is the chunk id

fun guard(answer: String, allowedHosts: Set<String>): String = LINK.replace(answer) { m ->
    val host = runCatching { URI(m.groupValues[2]).host }.getOrNull()   // null for mailto:, javascript: and the like
    if (host != null && host in allowedHosts) m.value else "[link removed]"
}

fun badCitations(answer: String, retrieved: List<String>): List<String> =
    CITE.findAll(answer).map { it.groupValues[1] }.filter { it !in retrieved }.toList()
