// Find every occurrence of many patterns of different lengths: one rolling pass per
// distinct length, each window looked up in a map of that length's pattern hashes.
import java.io.File

const val P = 1_000_000_007L
const val B = 131_071L                                   // a fixed base is fine here: we verify every hit

fun hash(s: String, from: Int, len: Int): Long {
    var h = 0L
    for (i in from until from + len) h = (h * B + s[i].code) % P
    return h
}

fun findAll(text: String, patterns: List<String>): Map<String, List<Int>> {
    val found = patterns.associateWith { mutableListOf<Int>() }
    for ((len, group) in patterns.distinct().groupBy { it.length }) {
        if (len == 0 || len > text.length) continue
        val byHash = group.groupBy { hash(it, 0, len) }  // hash -> patterns of this length with that hash
        var high = 1L
        repeat(len - 1) { high = high * B % P }
        var h = hash(text, 0, len)
        for (i in 0..text.length - len) {
            if (i > 0) h = ((h - text[i - 1].code * high % P + P) % P * B + text[i + len - 1].code) % P
            byHash[h]?.forEach { p -> if (text.regionMatches(i, p, 0, len)) found.getValue(p) += i }
        }
    }
    return found
}

fun main() {
    println(findAll("abracadabra", listOf("abra", "cad", "a", "zzz")))
    val book = File("data/alice.txt").readText()
    val phrases = listOf("Cheshire Cat", "Mock Turtle", "Queen", "off with her head", "Off with her head", "treacle")
    val t0 = System.nanoTime()
    val r = findAll(book, phrases)
    val ms = (System.nanoTime() - t0) / 1e6
    for (p in phrases) {
        var count = 0
        var i = book.indexOf(p)
        while (i >= 0) { count++; i = book.indexOf(p, i + 1) }
        println("%-18s %3d (indexOf: %d)".format(p, r.getValue(p).size, count))
    }
    println("${phrases.size} phrases, ${phrases.map { it.length }.distinct().size} distinct lengths, %.1f ms".format(ms))
}
