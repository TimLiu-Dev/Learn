fun applyLayers(layers: List<List<Pair<String, String>>>): Map<String, String> {
    val fs = sortedMapOf<String, String>()
    for (layer in layers) for ((path, content) in layer) {
        if (path.substringAfterLast('/').startsWith(".wh.")) {
            val target = path.replace(".wh.", "")
            fs.keys.removeIf { it.startsWith(target) }       // also deletes etc/conf.dx
        } else fs[path] = content
    }
    return fs
}
