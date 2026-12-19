data class Command(val argv: List<String>, val input: String? = null, val output: String? = null)

fun tokenize(line: String): List<String> {
    val tokens = mutableListOf<String>()
    val word = StringBuilder()
    var quoted = false
    fun flush() { if (word.isNotEmpty()) { tokens += word.toString(); word.clear() } }
    for (c in line) {
        when {
            c == '\'' -> quoted = !quoted
            quoted -> word.append(c)
            c.isWhitespace() -> flush()
            c in "|<>" -> { flush(); tokens += c.toString() }
            else -> word.append(c)
        }
    }
    flush()
    return tokens
}

fun parse(line: String): List<Command> {
    val tokens = tokenize(line)
    if (tokens.isEmpty()) return emptyList()
    val stages = mutableListOf<Command>()
    var argv = mutableListOf<String>()
    var input: String? = null
    var output: String? = null
    fun endStage() {
        if (argv.isEmpty() && stages.isNotEmpty()) return            // forgives "ls |": a missing stage
        stages += Command(argv, input, output)
        argv = mutableListOf(); input = null; output = null
    }
    var i = 0
    while (i < tokens.size) {
        when (val t = tokens[i]) {
            "|" -> endStage()
            "<", ">" -> {
                val file = tokens.getOrNull(i + 1)
                if (file == null || file in setOf("|", "<", ">")) throw IllegalArgumentException("syntax error")
                if (t == "<") input = file else output = file
                i++
            }
            else -> argv += t
        }
        i++
    }
    endStage()
    return stages
}
