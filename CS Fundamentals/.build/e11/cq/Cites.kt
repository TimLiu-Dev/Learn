fun main() {
    val cite = Regex("""(?<!!)\[([a-z]+#\d+)]""")
    val answer = "![a#1](https://x.example/a.png) Ten books [b#2], see [C#3] and [d#4]."
    println(cite.findAll(answer).map { it.groupValues[1] }.toList())
}
