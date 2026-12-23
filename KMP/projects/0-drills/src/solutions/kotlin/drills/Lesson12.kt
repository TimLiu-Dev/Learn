package drills

private val prefixes = listOf("https://fieldnotes.dev/", "fieldnotes://")
private val validId = Regex("[A-Za-z0-9_-]+")

fun backStackFor(url: String): List<Route> {
    val home = listOf(Route.Home)
    val prefix = prefixes.firstOrNull { url.startsWith(it) } ?: return home
    val path = url.removePrefix(prefix).substringBefore('?').substringBefore('#').trimEnd('/')
    val parts = path.split('/')
    val id = parts.getOrNull(1)?.takeIf { validId.matches(it) } ?: return home
    return when {
        parts.first() != "notes" -> home
        parts.size == 2 -> listOf(Route.Home, Route.Note(id))
        parts.size == 3 && parts[2] == "edit" -> listOf(Route.Home, Route.Note(id), Route.EditNote(id))
        else -> home
    }
}
