// What does String.indexOf really do? Time it on two adversarial patterns,
// before and after the JIT has compiled it (L16: warm up before you measure).
fun bestMs(text: String, pat: String): Double {
    var best = Long.MAX_VALUE
    var sink = 0
    repeat(7) {
        val t0 = System.nanoTime(); sink += text.indexOf(pat); best = minOf(best, System.nanoTime() - t0)
    }
    check(sink == -7)                                    // never found: uses the result
    return best / 1e6
}

fun table(text: String) {
    println("     m   a…ab ms   ba…a ms")
    for (m in listOf(10, 100, 200, 300, 1000)) {
        val endsInB = "a".repeat(m - 1) + "b"            // bad for a left-to-right scan
        val startsWithB = "b" + "a".repeat(m - 1)        // bad for a right-to-left scan (BMH)
        println("%6d %9.2f %9.2f".format(m, bestMs(text, endsInB), bestMs(text, startsWithB)))
    }
}

fun main() {
    val text = "a".repeat(1_000_000)
    println("cold (indexOf not yet compiled by C2):")
    table(text)
    val small = "abcdefghijklmnopqrstuvwxyz".repeat(40)
    var s = 0
    for (i in 0 until 200_000) s += small.indexOf("xyzabcdefghijq" + ('a' + i % 3))   // warm-up calls
    check(s == -200_000)
    println("warm (after 200,000 warm-up calls):")
    table(text)
}
