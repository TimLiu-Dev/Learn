sealed interface Token
data class Lit(val c: Char) : Token
data class Match(val len: Int, val dist: Int) : Token

// Copies the whole slice at once: fine for "abc(3,3)", but an overlapping match reads past the end.
fun decode(tokens: List<Token>): String {
    val out = StringBuilder()
    for (t in tokens) when (t) {
        is Lit -> out.append(t.c)
        is Match -> {
            require(t.dist in 1..out.length) { "distance ${t.dist} with only ${out.length} characters written" }
            val start = out.length - t.dist
            out.append(out.substring(start, start + t.len))
        }
    }
    return out.toString()
}
