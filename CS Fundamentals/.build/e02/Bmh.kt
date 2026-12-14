// Boyer–Moore–Horspool: compare the window right to left, then jump by the
// bad-character shift of the text char under the pattern's last position.
import java.io.File

var comparisons = 0L
fun same(a: Char, b: Char): Boolean { comparisons++; return a == b }

// shift[c] = how far the window may jump when c sits under the pattern's last position.
fun shiftTable(pat: String): IntArray {
    val m = pat.length
    val shift = IntArray(Char.MAX_VALUE.code + 1) { m }  // c not in the pattern: jump the whole length
    for (i in 0 until m - 1) shift[pat[i].code] = m - 1 - i  // later occurrences overwrite: the last one wins
    return shift                                         // (the final char is left out, or a shift could be 0)
}

fun bmhSearch(text: String, pat: String): List<Int> {
    require(pat.isNotEmpty()) { "empty pattern" }
    val m = pat.length
    val shift = shiftTable(pat)
    val out = mutableListOf<Int>()
    var s = 0                                            // where the window starts
    while (s <= text.length - m) {
        var j = m - 1
        while (j >= 0 && same(text[s + j], pat[j])) j--  // right to left
        if (j < 0) out += s
        s += shift[text[s + m - 1].code]
    }
    return out
}

fun main() {
    val t = shiftTable("abcab")
    println("shifts for abcab: a=${t['a'.code]} b=${t['b'.code]} c=${t['c'.code]} z=${t['z'.code]}")

    val book = File("data/alice.txt").readText()
    val n = book.length
    println("\nnatural text: the book, n = $n")
    println("pattern                 m  matches  comparisons  per text char  agrees with indexOf")
    for (p in listOf("the", "Alice", "Wonderland", "Queen of Hearts", "said the Mock Turtle")) {
        comparisons = 0
        val found = bmhSearch(book, p)
        val expected = generateSequence(book.indexOf(p)) { i -> book.indexOf(p, i + 1).takeIf { it >= 0 } }
            .takeWhile { it >= 0 }.toList()
        println("%-22s %2d %8d %12d %14.3f  %b".format("\"$p\"", p.length, found.size, comparisons,
            comparisons.toDouble() / n, found == expected))
    }

    val text = "a".repeat(1_000_000)
    println("\nadversarial text: a × 1000000, pattern = b + a × (m-1)")
    println("     m   comparisons  per text char      ms")
    for (m in listOf(10, 100, 1000)) {
        val pat = "b" + "a".repeat(m - 1)
        comparisons = 0
        val t0 = System.nanoTime()
        bmhSearch(text, pat)
        println("%6d %13d %14.1f %7.1f".format(m, comparisons, comparisons / 1e6, (System.nanoTime() - t0) / 1e6))
    }
}
