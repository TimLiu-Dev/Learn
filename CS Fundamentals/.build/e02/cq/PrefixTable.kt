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

fun main() {
    println(prefixFunction("abaab").toList())
}
