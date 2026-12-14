// pi[i] = length of the longest proper prefix of s[0..i] that is also a suffix of it.
fun prefixFunction(s: String): IntArray {
    val pi = IntArray(s.length)
    TODO("fill pi in one left-to-right pass, falling back with k = pi[k - 1] on a mismatch")
}

// The shortest t such that s == t.repeat(k) for some whole k.
fun repeatUnit(s: String): String {
    TODO("use the candidate period n - pi[n - 1]")
}
