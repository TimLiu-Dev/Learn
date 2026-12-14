fun vint(value: Int): List<String> {
    val out = mutableListOf<String>()
    var v = value
    while (v >= 0x80) {
        out += "%02x".format((v and 0x7F) or 0x80)
        v = v ushr 7
    }
    out += "%02x".format(v)
    return out
}

fun main() {
    val docs = listOf(1000, 1003, 1300)
    val gaps = docs.zipWithNext { a, b -> b - a }
    println((vint(docs[0]) + gaps.flatMap(::vint)).joinToString(" "))
}
