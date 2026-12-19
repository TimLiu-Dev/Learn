import java.util.Locale
import java.util.Random
import kotlin.math.sqrt

fun allocateMax(n: Int, d: Int, rnd: Random): Int {
    val load = IntArray(n)
    var max = 0
    repeat(n) {
        var best = rnd.nextInt(n)
        for (k in 1 until d) {
            val other = rnd.nextInt(n)
            if (load[other] < load[best]) best = other
        }
        if (++load[best] > max) max = load[best]
    }
    return max
}

fun mean(xs: DoubleArray) = xs.sum() / xs.size
fun sd(xs: DoubleArray): Double { val m = mean(xs); return sqrt(xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)) }

// Georges et al.: steady state starts once the coefficient of variation of the last k iterations is below the threshold
fun steadyStart(t: DoubleArray, k: Int, threshold: Double): Int {
    for (i in k - 1 until t.size) {
        val w = t.copyOfRange(i - k + 1, i + 1)
        if (sd(w) / mean(w) < threshold) return i - k + 1
    }
    return -1
}

fun main() {
    val n = 1_000_000; val iters = 40; val k = 5
    val ms = Array(3) { DoubleArray(iters) }
    var sink = 0L                                                    // use every result, so the JIT can't drop the work (L16)
    for (i in 0 until iters)
        for (d in 1..2) {                                            // interleave d = 1 and d = 2, so drift hits both alike
            val t0 = System.nanoTime()
            sink += allocateMax(n, d, Random(i.toLong()))
            ms[d][i] = (System.nanoTime() - t0) / 1e6
        }
    val steady = arrayOfNulls<DoubleArray>(3)
    for (d in 1..2) {
        val first = (0 until 6).joinToString("") { String.format(Locale.ROOT, " %.1f", ms[d][it]) }
        val s = steadyStart(ms[d], k, 0.02).let { if (it < 0) iters - 10 else it }   // never settled: keep the last 10
        val st = ms[d].copyOfRange(s, iters).also { steady[d] = it }
        val m = mean(st); val half = 1.96 * sd(st) / sqrt(st.size.toDouble())
        println(String.format(Locale.ROOT, "d = %d: first iterations (ms)%s ...; steady from iteration %d: mean %.2f ms, 95%% CI [%.2f, %.2f], n = %d",
            d, first, s, m, m - half, m + half, st.size))
    }
    // bootstrap the ratio of means (E32): resample each side's steady iterations with replacement
    val one = steady[1]!!; val two = steady[2]!!
    val rnd = Random(7)
    val ratios = DoubleArray(2000) {
        val a = (0 until two.size).sumOf { two[rnd.nextInt(two.size)] }
        val b = (0 until one.size).sumOf { one[rnd.nextInt(one.size)] }
        (a / two.size) / (b / one.size)
    }.sorted()
    println(String.format(Locale.ROOT, "time ratio d=2 / d=1: %.3f, bootstrap 95%% CI [%.3f, %.3f]   (sink %d)",
        mean(two) / mean(one), ratios[49], ratios[1949], sink))
}
