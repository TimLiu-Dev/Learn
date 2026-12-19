import java.util.Locale

// T(n) = a·T(n/b) + f(n), with T(1) = 1, for n a power of b.
fun t(a: Int, b: Int, f: (Long) -> Long, n: Long): Long =
    if (n == 1L) 1 else a * t(a, b, f, n / b) + f(n)

// The same cost, read off the recursion tree one level at a time:
// level j has a^j nodes of size n / b^j; the last entry is the a^L leaves, costing T(1) = 1 each.
fun levels(a: Int, b: Int, f: (Long) -> Long, n: Long): List<Long> {
    val out = mutableListOf<Long>()
    var nodes = 1L
    var size = n
    while (size > 1) {
        out += nodes * f(size)
        nodes *= a
        size /= b
    }
    out += nodes
    return out
}

fun lg(n: Long) = 63 - java.lang.Long.numberOfLeadingZeros(n)
fun pow(x: Long, e: Int): Long { var r = 1L; repeat(e) { r *= x }; return r }

class Rec(val name: String, val a: Int, val f: (Long) -> Long, val guessName: String, val guess: (Long) -> Long)

fun main() {
    val recs = listOf(
        Rec("2T(n/2) + n^2", 2, { it * it }, "n^2", { it * it }),
        Rec("2T(n/2) + n", 2, { it }, "n lg n", { it * lg(it) }),
        Rec("3T(n/2) + n", 3, { it }, "n^lg 3", { pow(3, lg(it)) }),        // n^(lg 3) = 3^(lg n)
        Rec("2T(n/2) + n lg n", 2, { it * lg(it) }, "n lg^2 n", { it * lg(it) * lg(it) }),
    )
    println("level costs for n = 1024, root first, leaves last")
    for (r in recs) {
        val lv = levels(r.a, 2, r.f, 1024)
        check(lv.sum() == t(r.a, 2, r.f, 1024)) { "the levels must add up to T(n)" }
        val shown = (lv.take(3) + lv.takeLast(2)).map { it.toString() }
        println(String.format(Locale.ROOT, "  %-17s %s ... %s  (sum %d)", r.name,
            shown.take(3).joinToString(" "), shown.takeLast(2).joinToString(" "), lv.sum()))
    }
    println()
    println(String.format(Locale.ROOT, "  %-17s %-9s %8s %8s %8s", "T(n) / guess", "guess", "n=2^10", "n=2^15", "n=2^20"))
    for (r in recs) {
        val ratios = listOf(10, 15, 20).map { k ->
            val n = 1L shl k
            String.format(Locale.ROOT, "%8.4f", t(r.a, 2, r.f, n).toDouble() / r.guess(n))
        }
        println(String.format(Locale.ROOT, "  %-17s %-9s %s", r.name, r.guessName, ratios.joinToString(" ")))
    }
}
