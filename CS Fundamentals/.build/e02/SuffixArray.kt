// Suffix arrays: every suffix of s, sorted. Then substring search is binary search,
// and repeats show up as long common prefixes between neighbours.
import java.io.File

// Compare suffixes a and b in place, char by char (no substring copies).
fun compareSuffixes(s: String, a: Int, b: Int): Int {
    var i = a; var j = b
    while (i < s.length && j < s.length) {
        if (s[i] != s[j]) return s[i].compareTo(s[j])
        i++; j++
    }
    return (s.length - i).compareTo(s.length - j)        // the one that ran out first is a prefix: smaller
}

// Naive: sort the suffixes with that comparator. O(n log n) comparisons, each up to O(n): O(n² log n).
fun naiveSuffixArray(s: String): IntArray =
    s.indices.sortedWith { a, b -> compareSuffixes(s, a, b) }.toIntArray()

// Prefix doubling: sort by the first 1, 2, 4, 8 … chars, each round reusing the last round's ranks.
// About log n rounds of an O(n log n) sort: O(n log² n).
fun suffixArray(s: String): IntArray {
    val n = s.length
    if (n == 0) return IntArray(0)
    var rank = IntArray(n) { s[it].code }                // round 0: rank = the first char
    val sa = Array(n) { it }
    var k = 1
    while (true) {
        val r = rank
        val kk = k
        val second = { i: Int -> if (i + kk < n) r[i + kk] else -1 }   // rank of the next k chars; -1 = past the end
        val byPair = Comparator<Int> { a, b -> if (r[a] != r[b]) r[a].compareTo(r[b]) else second(a).compareTo(second(b)) }
        sa.sortWith(byPair)
        val next = IntArray(n)
        for (i in 1 until n) next[sa[i]] = next[sa[i - 1]] + if (byPair.compare(sa[i - 1], sa[i]) < 0) 1 else 0
        rank = next
        if (rank[sa[n - 1]] == n - 1) break              // all ranks distinct: fully sorted
        k *= 2
    }
    return sa.toIntArray()
}

// Kasai: lcp[i] = longest common prefix of suffixes sa[i-1] and sa[i], in O(n) total.
fun lcpArray(s: String, sa: IntArray): IntArray {
    val n = s.length
    val rank = IntArray(n).also { r -> sa.forEachIndexed { i, p -> r[p] = i } }
    val lcp = IntArray(n)
    var h = 0
    for (i in 0 until n) {                               // suffixes in text order, not sorted order
        if (rank[i] == 0) { h = 0; continue }
        val j = sa[rank[i] - 1]                          // the suffix sorted just before suffix i
        while (i + h < n && j + h < n && s[i + h] == s[j + h]) h++
        lcp[rank[i]] = h
        if (h > 0) h--                                   // dropping one char keeps at least h - 1 in common
    }
    return lcp
}

// Compare the first pat.length chars of suffix start with pat.
fun comparePrefix(s: String, start: Int, pat: String): Int {
    for (k in pat.indices) {
        if (start + k == s.length) return -1             // suffix ran out: it sorts before pat
        if (s[start + k] != pat[k]) return s[start + k].compareTo(pat[k])
    }
    return 0
}

// All suffixes that start with pat sit in one block of sa. Two binary searches find it: O(m log n).
fun count(s: String, sa: IntArray, pat: String): Int {
    fun firstWhere(pred: (Int) -> Boolean): Int {        // first index in sa where pred holds (L18 lower bound)
        var lo = 0; var hi = sa.size
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (pred(sa[mid])) hi = mid else lo = mid + 1 }
        return lo
    }
    return firstWhere { comparePrefix(s, it, pat) > 0 } - firstWhere { comparePrefix(s, it, pat) >= 0 }
}

fun longestRepeated(s: String, sa: IntArray, lcp: IntArray): String {
    val i = lcp.indices.maxByOrNull { lcp[it] } ?: return ""
    return s.substring(sa[i], sa[i] + lcp[i])
}

fun ms(block: () -> Unit): String { block(); val t0 = System.nanoTime(); block(); return "%.0f ms".format((System.nanoTime() - t0) / 1e6) }

fun main() {
    val b = "banana"
    val sa = suffixArray(b)
    val lcp = lcpArray(b, sa)
    println(" i  sa[i]  lcp  suffix")
    for (i in sa.indices) println("%2d %5d %4d  %s".format(i, sa[i], lcp[i], b.substring(sa[i])))
    println("count(\"ana\") = ${count(b, sa, "ana")}, longest repeated = \"${longestRepeated(b, sa, lcp)}\"")

    val raw = File("data/alice.txt").readText()
    val book = raw.substringAfter("*** START OF").substringBefore("*** END OF")
        .lowercase().replace(Regex("[^a-z]+"), " ")       // letters only, as in Part 2's plagiarism check
    val bsa = suffixArray(book)
    check(bsa.contentEquals(naiveSuffixArray(book)))     // the two builds agree
    var n = 0; var i = book.indexOf("mock turtle")
    while (i >= 0) { n++; i = book.indexOf("mock turtle", i + 1) }
    println("\nbook: ${book.length} chars; count(\"mock turtle\") = ${count(book, bsa, "mock turtle")} (indexOf loop: $n)")
    val blcp = lcpArray(book, bsa)
    val rep = longestRepeated(book, bsa, blcp)
    println("longest repeated substring (${rep.length} chars): \"$rep\"")

    println("\nbuild times           naive  doubling")
    println("the book          %8s %9s".format(ms { naiveSuffixArray(book) }, ms { suffixArray(book) }))
    for (len in listOf(10_000, 20_000, 40_000)) {        // a periodic text: neighbours share long prefixes
        val ab = "ab".repeat(len / 2)
        println("ab… (n = %6d) %8s %9s".format(len, ms { naiveSuffixArray(ab) }, ms { suffixArray(ab) }))
    }
}
