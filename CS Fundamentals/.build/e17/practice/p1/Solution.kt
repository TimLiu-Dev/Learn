// A layer is a list of (path, content) entries. Paths look like "etc/motd": no leading slash, no directory entries.
fun applyLayers(layers: List<List<Pair<String, String>>>): Map<String, String> {
    val fs = sortedMapOf<String, String>()
    for (layer in layers) for ((path, content) in layer) {
        val dir = path.substringBeforeLast('/', "")
        val name = path.substringAfterLast('/')
        if (name.startsWith(".wh.")) {
            val target = (if (dir.isEmpty()) "" else "$dir/") + name.removePrefix(".wh.")
            fs.keys.removeIf { it == target || it.startsWith("$target/") }   // the file, or a whole directory
        } else {
            fs[path] = content
        }
    }
    return fs
}
