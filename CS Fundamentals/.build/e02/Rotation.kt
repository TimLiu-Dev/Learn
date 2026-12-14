// Is b a rotation of a? "erbottlewat" is "waterbottle" cut and swapped.
// Every rotation of a appears inside a + a, so one KMP search answers it in O(n).
fun prefixFunction(p: String): IntArray {
    val pi = IntArray(p.length)
    var k = 0
    for (i in 1 until p.length) {
        while (k > 0 && p[i] != p[k]) k = pi[k - 1]
        if (p[i] == p[k]) k++
        pi[i] = k
    }
    return pi
}

fun contains(text: String, pat: String): Boolean {
    if (pat.isEmpty()) return true
    val pi = prefixFunction(pat)
    var k = 0
    for (c in text) {
        while (k > 0 && c != pat[k]) k = pi[k - 1]
        if (c == pat[k]) k++
        if (k == pat.length) return true
    }
    return false
}

fun isRotation(a: String, b: String) = a.length == b.length && contains(a + a, b)

fun main() {
    println(isRotation("waterbottle", "erbottlewat"))    // true
    println(isRotation("waterbottle", "erbottlewta"))    // false: same letters, wrong order
    println(isRotation("aa", "aaa"))                     // false: "aaa" is in "aaaa", but lengths differ
    println(isRotation("", ""))                          // true: the empty string rotates to itself
    val a = "ab".repeat(500_000) + "c"                   // 1,000,001 chars
    val b = a.substring(1) + a[0]
    val t0 = System.nanoTime()
    val r = isRotation(a, b)
    println("1,000,001 chars: $r in %.1f ms".format((System.nanoTime() - t0) / 1e6))
}
