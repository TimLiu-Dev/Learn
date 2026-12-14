fun main() {
    val layers = listOf(mapOf("motd" to "base"), mapOf("motd" to "app"), mapOf("tz" to "UTC"))
    val root = mutableMapOf<String, String>()
    for (layer in layers.reversed()) root.putAll(layer)      // apply the layers
    println(root)
}
