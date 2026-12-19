data class Command(val argv: List<String>, val input: String? = null, val output: String? = null)

fun tokenize(line: String): List<String> {
    TODO("split on spaces; | < > are tokens on their own; '...' keeps spaces in a word")
}

fun parse(line: String): List<Command> {
    TODO("walk the tokens: words go to argv, < and > take the next word, | starts a new stage")
}
