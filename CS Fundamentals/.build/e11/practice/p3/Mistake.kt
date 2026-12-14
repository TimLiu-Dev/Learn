import java.net.URI

val LINK = Regex("""!?\[([^\]]*)]\(([^)\s]+)\)""")
val CITE = Regex("""(?<!!)\[([a-z]+#\d+)]""")

// Checks that the URL *mentions* an allowed host, instead of comparing the host itself.
fun guard(answer: String, allowedHosts: Set<String>): String = LINK.replace(answer) { m ->
    if (allowedHosts.any { it in m.groupValues[2] }) m.value else "[link removed]"
}

fun badCitations(answer: String, retrieved: List<String>): List<String> =
    CITE.findAll(answer).map { it.groupValues[1] }.filter { it !in retrieved }.toList()
