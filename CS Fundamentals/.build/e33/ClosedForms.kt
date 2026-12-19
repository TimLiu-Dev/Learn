// T(n) = a·T(n/b) + f(n), with T(1) = 1, for n a power of b (as in Recurrences.kt).
fun t(a: Int, b: Int, f: (Long) -> Long, n: Long): Long =
    if (n == 1L) 1 else a * t(a, b, f, n / b) + f(n)

fun lg(n: Long) = 63 - java.lang.Long.numberOfLeadingZeros(n)
fun pow(x: Long, e: Int): Long { var r = 1L; repeat(e) { r *= x }; return r }

class Claim(val rec: String, val a: Int, val f: (Long) -> Long, val formula: String, val closed: (Long) -> Long, val theta: String)

fun main() {
    val claims = listOf(
        // r = 7/4 > 1: n^2 · ((7/4)^(L+1) - 1) / (3/4), and n^2 · (7/4)^L = 7^L
        Claim("7T(n/2) + n^2", 7, { it * it }, "(7·7^L - 4n^2) / 3", { (7 * pow(7, lg(it)) - 4 * it * it) / 3 }, "n^lg 7"),
        // r = 1/2 < 1: n · (2 - 2^-L) = 2n - 1
        Claim("T(n/2) + n", 1, { it }, "2n - 1", { 2 * it - 1 }, "n"),
        // r = 1: L + 1 equal levels of n^2
        Claim("4T(n/2) + n^2", 4, { it * it }, "n^2 (L + 1)", { it * it * (lg(it) + 1) }, "n^2 log n"),
        // not master form: level j costs n(L - j), plus n leaves
        Claim("2T(n/2) + n lg n", 2, { it * lg(it) }, "n L(L + 1)/2 + n", { it * lg(it) * (lg(it) + 1) / 2 + it }, "n log^2 n"),
    )
    for (c in claims) {
        val bad = (0..20).map { 1L shl it }.filter { n -> t(c.a, 2, c.f, n) != c.closed(n) }
        val verdict = if (bad.isEmpty()) "exact for n = 1 .. 2^20" else "WRONG at n = $bad"
        println("%-17s = %-19s %-13s %s".format(c.rec, c.formula, "Θ(${c.theta})", verdict))
    }
}
