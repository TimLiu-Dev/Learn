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

// Mistake: an exact-match binary search finds ONE suffix starting with pat, so it counts 0 or 1.
fun count(s: String, sa: IntArray, pat: String): Int {
    var lo = 0; var hi = sa.size - 1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val c = comparePrefix(s, sa[mid], pat)
        if (c == 0) return 1 else if (c < 0) lo = mid + 1 else hi = mid - 1
    }
    return 0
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
