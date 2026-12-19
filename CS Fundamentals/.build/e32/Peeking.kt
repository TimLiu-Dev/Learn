import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sqrt

val rnd = Random(7)

fun phi(z: Double): Double {                                  // standard normal CDF, Simpson as in E31
    val n = 200
    val h = z / n
    var sum = 1.0 + exp(-z * z / 2)
    for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * exp(-(i * h) * (i * h) / 2)
    return 0.5 + sum * h / 3 / sqrt(2 * Math.PI)
}

fun pValue(convA: Int, nA: Int, convB: Int, nB: Int): Double {
    val pool = (convA + convB).toDouble() / (nA + nB)
    val se = sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB))
    if (se == 0.0) return 1.0
    return 2 * (1 - phi(abs((convB.toDouble() / nB - convA.toDouble() / nA) / se)))
}

fun binomial(n: Int, p: Double): Int { var k = 0; repeat(n) { if (rnd.nextDouble() < p) k++ }; return k }
fun f(x: Double) = String.format(Locale.ROOT, "%.3f", x)

// Users per arm to detect p1 → p2 with a two-sided 5% test and 80% power.
fun sampleSize(p1: Double, p2: Double): Int {
    val zAlpha = 1.959964                                     // Φ⁻¹(0.975)
    val zPower = 0.841621                                     // Φ⁻¹(0.80)
    val d = p2 - p1
    return ceil((zAlpha + zPower) * (zAlpha + zPower) * (p1 * (1 - p1) + p2 * (1 - p2)) / (d * d)).toInt()
}

fun power(n: Int, p1: Double, p2: Double, runs: Int): Double {
    var significant = 0
    repeat(runs) { if (pValue(binomial(n, p1), n, binomial(n, p2), n) < 0.05) significant++ }
    return significant.toDouble() / runs
}

fun main() {
    val n = sampleSize(0.10, 0.11)
    println("1. To detect 10% → 11% you need $n users per arm")
    println("2. Power by simulation (1000 experiments each, true lift 10% → 11%):")
    for (size in listOf(2000, n / 2, n)) println("   ${String.format(Locale.ROOT, "%,6d", size)} per arm: significant in ${f(power(size, 0.10, 0.11, 1000))}")

    println("3. Peeking: 10,000 A/A tests (no real difference), 10,000 users per arm, checked every 500")
    var stoppedEarly = 0
    var atEnd = 0
    repeat(10_000) {
        var a = 0
        var b = 0
        var stopped = false
        for (look in 1..20) {
            a += binomial(500, 0.1)
            b += binomial(500, 0.1)
            if (!stopped && pValue(a, look * 500, b, look * 500) < 0.05) stopped = true
        }
        if (stopped) stoppedEarly++
        if (pValue(a, 10_000, b, 10_000) < 0.05) atEnd++
    }
    println("   'significant' at some look: ${f(stoppedEarly / 10_000.0)}   significant at the planned end only: ${f(atEnd / 10_000.0)}")
}
