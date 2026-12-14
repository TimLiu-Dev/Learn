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
    fun firstWhere(pred: (Int) -> Boolean): Int {        // lower bound: first index where pred holds
        var lo = 0; var hi = sa.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (pred(sa[mid])) hi = mid else lo = mid + 1
        }
        return lo
    }
    return firstWhere { comparePrefix(s, it, pat) > 0 } - firstWhere { comparePrefix(s, it, pat) >= 0 }
}

fun longestRepeated(s: String, sa: IntArray): String {
    var best = ""
    for (i in 1 until sa.size) {
        val a = sa[i - 1]; val b = sa[i]
        var h = 0
        while (a + h < s.length && b + h < s.length && s[a + h] == s[b + h]) h++
        if (h > best.length) best = s.substring(b, b + h)
    }
    return best
}
