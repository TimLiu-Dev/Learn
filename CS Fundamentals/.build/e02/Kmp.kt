// Naive search vs Knuth–Morris–Pratt. Both count character comparisons, so the
// difference shows up as a number, not just a time.
import java.io.File

var comparisons = 0L
fun same(a: Char, b: Char): Boolean { comparisons++; return a == b }

// Try every start; compare left to right until a mismatch. O(n·m) in the worst case.
fun naiveSearch(text: String, pat: String): List<Int> {
    val out = mutableListOf<Int>()
    for (s in 0..text.length - pat.length) {
        var j = 0
        while (j < pat.length && same(text[s + j], pat[j])) j++
        if (j == pat.length) out += s
    }
    return out
}

// pi[i] = length of the longest proper prefix of pat[0..i] that is also a suffix of it.
fun prefixFunction(pat: String): IntArray {
    val pi = IntArray(pat.length)
    var k = 0                                            // length of the current border
    for (i in 1 until pat.length) {
        while (k > 0 && pat[i] != pat[k]) k = pi[k - 1]  // fall back to the next shorter border
        if (pat[i] == pat[k]) k++
        pi[i] = k
    }
    return pi
}

// KMP: i only moves forward through the text. On a mismatch, the pattern slides by
// reusing what we already matched (k = pi[k - 1]) instead of re-reading the text. O(n + m).
fun kmpSearch(text: String, pat: String): List<Int> {
    require(pat.isNotEmpty()) { "empty pattern" }
    val pi = prefixFunction(pat)
    val out = mutableListOf<Int>()
    var k = 0                                            // how many pattern chars match so far
    for (i in text.indices) {
        while (k > 0 && !same(text[i], pat[k])) k = pi[k - 1]
        if (k == 0 && !same(text[i], pat[0])) continue
        k++
        if (k == pat.length) { out += i - k + 1; k = pi[k - 1] }
    }
    return out
}

// Best of 5 runs, in ms. Returns the last result too, so the JIT can't drop the work.
fun <T> best(block: () -> T): Pair<Double, T> {
    var bestNs = Long.MAX_VALUE
    var r: T? = null
    repeat(5) {
        val t0 = System.nanoTime(); r = block(); bestNs = minOf(bestNs, System.nanoTime() - t0)
    }
    return bestNs / 1e6 to r!!
}

fun main() {
    println("pi(ababaca) = ${prefixFunction("ababaca").toList()}")
    println("pi(aabaaab) = ${prefixFunction("aabaaab").toList()}")
    println("kmp(abababca, abab) = ${kmpSearch("abababca", "abab")}")   // overlapping matches count

    val book = File("data/alice.txt").readText()
    comparisons = 0; val a = naiveSearch(book, "Alice"); val naiveC = comparisons
    comparisons = 0; val b = kmpSearch(book, "Alice"); val kmpC = comparisons
    println("\"Alice\" in the book (n = ${book.length}): naive ${a.size} matches, $naiveC comparisons; " +
            "KMP ${b.size} matches, $kmpC comparisons")

    val n = 1_000_000
    val text = "a".repeat(n)                             // the adversarial text: all a's
    println("\ntext = a × $n, pattern = a × (m-1) + b (never found)")
    println("     m   naive comparisons    KMP comparisons   naive ms    KMP ms")
    for (m in listOf(10, 100, 1000)) {
        val pat = "a".repeat(m - 1) + "b"
        comparisons = 0; naiveSearch(text, pat); val nc = comparisons
        comparisons = 0; kmpSearch(text, pat); val kc = comparisons
        val (tn, _) = best { naiveSearch(text, pat).size }
        val (tk, _) = best { kmpSearch(text, pat).size }
        println("%6d %19d %18d %10.1f %9.1f".format(m, nc, kc, tn, tk))
    }
}
