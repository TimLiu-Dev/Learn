sealed interface Token
data class Lit(val c: Char) : Token
data class Match(val len: Int, val dist: Int) : Token

fun decode(tokens: List<Token>): String {
    val out = StringBuilder()
    for (t in tokens) when (t) {
        is Lit -> out.append(t.c)
        is Match -> {
            require(t.dist in 1..out.length) { "distance ${t.dist} with only ${out.length} characters written" }
            // One character at a time, so a copy can read characters it has just written.
            repeat(t.len) { out.append(out[out.length - t.dist]) }
        }
    }
    return out.toString()
}
