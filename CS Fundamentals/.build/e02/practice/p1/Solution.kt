// pi[i] = length of the longest proper prefix of s[0..i] that is also a suffix of it.
fun prefixFunction(s: String): IntArray {
    val pi = IntArray(s.length)
    var k = 0                                            // length of the current border
    for (i in 1 until s.length) {
        while (k > 0 && s[i] != s[k]) k = pi[k - 1]      // try the next shorter border
        if (s[i] == s[k]) k++
        pi[i] = k
    }
    return pi
}

// The shortest t such that s == t.repeat(k) for some whole k.
fun repeatUnit(s: String): String {
    if (s.isEmpty()) return s
    val n = s.length
    val p = n - prefixFunction(s)[n - 1]                 // s[i] == s[i + p] for every valid i
    return if (n % p == 0) s.substring(0, p) else s      // only a whole number of copies counts
}
