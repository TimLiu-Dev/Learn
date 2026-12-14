// pi[i] = length of the longest proper prefix of s[0..i] that is also a suffix of it.
fun prefixFunction(s: String): IntArray {
    val pi = IntArray(s.length)
    var k = 0
    for (i in 1 until s.length) {
        while (k > 0 && s[i] != s[k]) k = pi[k - 1]
        if (s[i] == s[k]) k++
        pi[i] = k
    }
    return pi
}

// Mistake: forgets to check that the period divides n.
fun repeatUnit(s: String): String {
    if (s.isEmpty()) return s
    val p = s.length - prefixFunction(s)[s.length - 1]
    return s.substring(0, p)
}
