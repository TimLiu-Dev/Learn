import java.util.Locale
import java.util.Random
import kotlin.math.ln
import kotlin.math.sqrt

fun maxLoad(n: Int, d: Int, rnd: Random): Int {
    val load = IntArray(n)
    var max = 0
    repeat(n) {
        var best = rnd.nextInt(n)
        for (k in 1 until d) {
            val other = rnd.nextInt(n)
            if (load[other] < load[best]) best = other
        }
        load[best]++
        if (load[best] > max) max = load[best]
    }
    return max
}

// E32's normal-approximation interval: mean ± 1.96 · s / √runs
fun ci(xs: IntArray): String {
    val mean = xs.average()
    val s = sqrt(xs.sumOf { (it - mean) * (it - mean) } / (xs.size - 1))
    val half = 1.96 * s / sqrt(xs.size.toDouble())
    return String.format(Locale.ROOT, "%5.2f [%5.2f, %5.2f]", mean, mean - half, mean + half)
}

fun main() {
    val runs = 30
    println("     n  d   mean max load [95% CI]   range   prediction")
    for (n in intArrayOf(1_000, 10_000, 100_000, 1_000_000)) {
        val lnn = ln(n.toDouble())
        for (d in 1..3) {
            val xs = IntArray(runs) { maxLoad(n, d, Random(it + 1L)) }       // seeds 1..30: every run can be redone
            val predicted = if (d == 1) lnn / ln(lnn) else ln(lnn) / ln(d.toDouble())
            val label = if (d == 1) "ln n/ln ln n" else "ln ln n/ln $d"
            println(String.format(Locale.ROOT, "%,9d  %d   %s   %d..%-3d  %.2f (%s)", n, d, ci(xs), xs.min(), xs.max(), predicted, label))
        }
    }
}
