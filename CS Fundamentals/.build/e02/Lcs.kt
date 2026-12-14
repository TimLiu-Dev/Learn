// Longest common substring of a and b: build one suffix array over a + SEP + b.
// The answer is the longest LCP between neighbours that start on different sides of SEP.
import java.io.File

const val SEP = '\u0001'                                 // a char that occurs in neither string

fun lcpArray(s: String, sa: IntArray): IntArray {
    val rank = IntArray(s.length).also { r -> sa.forEachIndexed { i, p -> r[p] = i } }
    val lcp = IntArray(s.length)
    var h = 0
    for (i in s.indices) {
        if (rank[i] == 0) { h = 0; continue }
        val j = sa[rank[i] - 1]
        while (i + h < s.length && j + h < s.length && s[i + h] == s[j + h]) h++
        lcp[rank[i]] = h
        if (h > 0) h--
    }
    return lcp
}

fun longestCommon(a: String, b: String): String {
    require(SEP !in a && SEP !in b)
    val s = a + SEP + b
    val sa = s.indices.sortedWith { x, y -> s.substring(x).compareTo(s.substring(y)) }.toIntArray()  // naive is fine here
    val lcp = lcpArray(s, sa)
    var best = 0; var at = 0
    for (i in 1 until s.length) {
        val inA = sa[i] < a.length; val prevInA = sa[i - 1] < a.length
        if (inA != prevInA && lcp[i] > best) { best = lcp[i]; at = sa[i] }   // SEP stops any LCP crossing it
    }
    return s.substring(at, at + best)
}

fun main() {
    println("\"${longestCommon("xabcdey", "zzbcdezz")}\"")
    println("\"${longestCommon("abc", "xyz")}\"")
    val book = File("data/alice.txt").readText().substringAfter("*** START OF").substringBefore("*** END OF")
        .lowercase().replace(Regex("[^a-z]+"), " ")
    // lastIndexOf: the contents page lists the same headings near the top
    val ch1 = book.substring(book.lastIndexOf("chapter i down"), book.lastIndexOf("chapter ii the pool"))
    val ch2 = book.substring(book.lastIndexOf("chapter ii the pool"), book.lastIndexOf("chapter iii a caucus"))
    println("chapters I and II share: \"${longestCommon(ch1, ch2)}\"")
}
