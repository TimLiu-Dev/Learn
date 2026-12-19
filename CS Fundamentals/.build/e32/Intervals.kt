import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

val rnd = Random(2032)

// Φ(z), the standard normal CDF: ½ plus the area under the bell curve from 0 to z (Simpson, as in E31).
fun phi(z: Double): Double {
    val n = 200
    val h = z / n
    var sum = 1.0 + exp(-z * z / 2)
    for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * exp(-(i * h) * (i * h) / 2)
    return 0.5 + sum * h / 3 / sqrt(2 * Math.PI)
}

fun mean(xs: DoubleArray) = xs.sum() / xs.size
fun sd(xs: DoubleArray): Double { val m = mean(xs); return sqrt(xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)) }
fun median(xs: DoubleArray): Double { val s = xs.sorted(); val n = s.size; return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2 }

// Two-sided p-value of a two-proportion z-test.
fun pValue(convA: Int, nA: Int, convB: Int, nB: Int): Double {
    val pool = (convA + convB).toDouble() / (nA + nB)
    val se = sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB))
    val z = (convB.toDouble() / nB - convA.toDouble() / nA) / se
    return 2 * (1 - phi(abs(z)))
}

fun binomial(n: Int, p: Double): Int { var k = 0; repeat(n) { if (rnd.nextDouble() < p) k++ }; return k }
fun f(x: Double) = String.format(Locale.ROOT, "%.3f", x)

fun main() {
    println("1. Φ(1.96) = ${String.format(Locale.ROOT, "%.6f", phi(1.96))}   Φ(1) = ${String.format(Locale.ROOT, "%.6f", phi(1.0))}")

    // 200 response times in ms: mostly fast, with a long tail
    val sample = DoubleArray(200) { 20 * exp(0.8 * rnd.nextGaussian()) }
    val m = mean(sample)
    val se = sd(sample) / sqrt(200.0)
    println("2. 200 latencies: mean ${f(m)} ms, 95% CI ${f(m - 1.96 * se)} to ${f(m + 1.96 * se)} (mean ± 1.96·s/√n)")
    val boot = DoubleArray(2000) { median(DoubleArray(200) { sample[rnd.nextInt(200)] }) }   // resample with replacement
    boot.sort()
    println("   median ${f(median(sample))} ms, bootstrap 95% CI ${f(boot[49])} to ${f(boot[1949])} (2.5th and 97.5th percentile of 2000 resampled medians)")

    var covered = 0
    repeat(2000) {
        val xs = DoubleArray(50) { -ln(1 - rnd.nextDouble()) }                                 // exponential, true mean 1
        val half = 1.96 * sd(xs) / sqrt(50.0)
        if (abs(mean(xs) - 1) < half) covered++
    }
    println("3. Coverage: 2000 intervals from 50 exponential draws each; ${f(covered / 2000.0)} contain the true mean (aim 0.95)")

    println("4. A 2000 users, 200 convert; B 2000 users, 245 convert: p = ${f(pValue(200, 2000, 245, 2000))}")
    var under5 = 0
    var under1 = 0
    var under50 = 0
    repeat(2000) {
        val p = pValue(binomial(2000, 0.1), 2000, binomial(2000, 0.1), 2000)                    // A/A: no real difference
        if (p < 0.05) under5++
        if (p < 0.01) under1++
        if (p < 0.5) under50++
    }
    println("5. 2000 A/A tests (both 10%): p < 0.01 in ${f(under1 / 2000.0)}, p < 0.05 in ${f(under5 / 2000.0)}, p < 0.5 in ${f(under50 / 2000.0)}")
}
