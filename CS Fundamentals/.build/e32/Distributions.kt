import java.util.Locale
import java.util.Random
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

val rnd = Random(32)                                     // java.util.Random, so Java gets the same numbers

fun bernoulli(p: Double) = if (rnd.nextDouble() < p) 1.0 else 0.0
fun binomial(n: Int, p: Double) = (1..n).sumOf { bernoulli(p) }
fun geometric(p: Double): Double { var k = 1; while (rnd.nextDouble() >= p) k++; return k.toDouble() }   // trials until the first success
fun poisson(lambda: Double): Double {                    // multiply uniforms until the product drops below e^-λ
    var k = 0
    var prod = rnd.nextDouble()
    while (prod > exp(-lambda)) { prod *= rnd.nextDouble(); k++ }
    return k.toDouble()
}
fun exponential(rate: Double) = -ln(1 - rnd.nextDouble()) / rate                                       // inverse of the CDF

fun f(x: Double) = String.format(Locale.ROOT, "%7.3f", x)

fun report(name: String, mean: Double, variance: Double, draw: () -> Double) {
    val n = 100_000
    var sum = 0.0
    var sumSq = 0.0
    repeat(n) { val x = draw(); sum += x; sumSq += x * x }
    val m = sum / n
    val v = (sumSq - n * m * m) / (n - 1)
    println("   ${name.padEnd(22)} mean ${f(m)} (theory ${f(mean)})   variance ${f(v)} (theory ${f(variance)})")
}

fun main() {
    println("1. 100,000 draws from each distribution")
    report("Bernoulli(0.3)", 0.3, 0.3 * 0.7) { bernoulli(0.3) }
    report("binomial(20, 0.3)", 6.0, 20 * 0.3 * 0.7) { binomial(20, 0.3) }
    report("geometric(0.2)", 5.0, 0.8 / 0.04) { geometric(0.2) }
    report("Poisson(4)", 4.0, 4.0) { poisson(4.0) }
    report("uniform(0, 1)", 0.5, 1.0 / 12) { rnd.nextDouble() }
    report("normal(0, 1)", 0.0, 1.0) { rnd.nextGaussian() }
    report("exponential(rate 2)", 0.5, 0.25) { exponential(2.0) }

    println("2. Law of large numbers: the running mean of a fair die")
    var total = 0L
    var rolls = 0
    for (checkpoint in listOf(10, 100, 1_000, 10_000, 100_000, 1_000_000)) {
        while (rolls < checkpoint) { total += rnd.nextInt(6) + 1; rolls++ }
        println("   after ${String.format(Locale.ROOT, "%,9d", rolls)} rolls   mean ${f(total.toDouble() / rolls)}")
    }

    println("3. Central limit theorem: means of 30 exponential(1) draws, 10,000 times")
    val se = 1 / sqrt(30.0)                              // σ / √n, with σ = 1
    var in1 = 0
    var in2 = 0
    var above = 0
    repeat(10_000) {
        val m = (1..30).sumOf { exponential(1.0) } / 30
        if (kotlin.math.abs(m - 1) < se) in1++
        if (kotlin.math.abs(m - 1) < 1.96 * se) in2++
        if (m > 1) above++
    }
    println("   within 1 SE ${f(in1 / 10_000.0)} (normal 0.683)   within 1.96 SE ${f(in2 / 10_000.0)} (normal 0.950)   above the mean ${f(above / 10_000.0)} (normal 0.500)")
}
