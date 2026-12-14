// Given: every suffix start of s, sorted by the suffix (naive build; fine for practice sizes).
fun suffixArray(s: String): IntArray = s.indices.sortedBy { s.substring(it) }.toIntArray()

// Given: the first pat.length chars of suffix start, compared with pat (a suffix that runs out sorts first).
fun comparePrefix(s: String, start: Int, pat: String): Int {
    for (k in pat.indices) {
        if (start + k == s.length) return -1
        if (s[start + k] != pat[k]) return s[start + k].compareTo(pat[k])
    }
    return 0
}

fun count(s: String, sa: IntArray, pat: String): Int {
    TODO("first index where comparePrefix > 0, minus first index where comparePrefix >= 0")
}

fun longestRepeated(s: String, sa: IntArray): String {
    TODO("the longest common prefix of any two neighbours in sa")
}
