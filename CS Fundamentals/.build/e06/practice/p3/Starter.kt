sealed interface Token
data class Lit(val c: Char) : Token
data class Match(val len: Int, val dist: Int) : Token

fun decode(tokens: List<Token>): String {
    val out = StringBuilder()
    for (t in tokens) when (t) {
        is Lit -> out.append(t.c)
        is Match -> TODO("check the distance, then copy len characters from dist back")
    }
    return out.toString()
}
