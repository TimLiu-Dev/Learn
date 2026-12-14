import java.net.URI

val LINK = Regex("""!?\[([^\]]*)]\(([^)\s]+)\)""")      // group 2 is the URL
val CITE = Regex("""(?<!!)\[([a-z]+#\d+)]""")           // group 1 is the chunk id

fun guard(answer: String, allowedHosts: Set<String>): String {
    TODO("LINK.replace(answer) { m -> ... } and check URI(url).host")
}

fun badCitations(answer: String, retrieved: List<String>): List<String> {
    TODO("find every CITE match and keep the ids not in retrieved")
}
