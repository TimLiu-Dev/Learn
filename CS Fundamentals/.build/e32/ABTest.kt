import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sqrt

object Stats {
    fun density(z: Double) = exp(-z * z / 2) / sqrt(2 * Math.PI)

    fun phi(z: Double): Double {                                    // Simpson from 0 to z (E31)
        val n = 200
        val h = z / n
        var sum = density(0.0) + density(z)
        for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * density(i * h)
        return 0.5 + sum * h / 3
    }

    fun quantile(p: Double): Double {                               // Φ⁻¹(p) by Newton's method (E31): Φ' = density
        var z = 0.0
        repeat(50) {
            val step = (phi(z) - p) / density(z)
            z -= step
            if (abs(step) < 1e-12) return z
        }
        error("no convergence for p = $p")
    }
}

data class Result(val rateA: Double, val rateB: Double, val diff: Double, val low: Double, val high: Double, val z: Double, val p: Double)

fun analyse(convA: Int, nA: Int, convB: Int, nB: Int, alpha: Double = 0.05): Result {
    val a = convA.toDouble() / nA
    val b = convB.toDouble() / nB
    val pool = (convA + convB).toDouble() / (nA + nB)
    val z = (b - a) / sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB))        // test: pooled, assumes no difference
    val p = 2 * (1 - Stats.phi(abs(z)))
    val se = sqrt(a * (1 - a) / nA + b * (1 - b) / nB)                      // interval: unpooled
    val zc = Stats.quantile(1 - alpha / 2)
    return Result(a, b, b - a, b - a - zc * se, b - a + zc * se, z, p)
}

fun sampleSize(p1: Double, p2: Double, alpha: Double = 0.05, power: Double = 0.8): Int {
    val z = Stats.quantile(1 - alpha / 2) + Stats.quantile(power)
    return ceil(z * z * (p1 * (1 - p1) + p2 * (1 - p2)) / ((p2 - p1) * (p2 - p1))).toInt()
}

val rnd = Random(2026)
fun binomial(n: Int, p: Double): Int { var k = 0; repeat(n) { if (rnd.nextDouble() < p) k++ }; return k }
fun f(x: Double, d: Int = 4) = String.format(Locale.ROOT, "%.${d}f", x)
var failures = 0
fun check(name: String, ok: Boolean) { println("${if (ok) "PASS" else "FAIL"} $name"); if (!ok) failures++ }

fun main() {
    println("z for 97.5% = ${f(Stats.quantile(0.975), 6)}   z for 80% = ${f(Stats.quantile(0.80), 6)}")
    val r = analyse(410, 4000, 480, 4000)
    println("A ${f(r.rateA)}  B ${f(r.rateB)}  difference ${f(r.diff)}  95% CI [${f(r.low)}, ${f(r.high)}]  z ${f(r.z, 2)}  p ${f(r.p)}")
    val n = sampleSize(0.10, 0.12)
    println("Plan: detect 10% → 12% at 5% significance with 80% power: $n users per arm")

    var falsePositives = 0
    repeat(4000) { if (analyse(binomial(n, 0.10), n, binomial(n, 0.10), n).p < 0.05) falsePositives++ }
    val fpr = falsePositives / 4000.0
    println("4000 A/A tests at the planned size: false-positive rate ${f(fpr, 3)}")
    check("false-positive rate is 5% within sampling noise (0.043 to 0.057)", abs(fpr - 0.05) < 0.007)

    var hits = 0
    repeat(1000) { if (analyse(binomial(n, 0.10), n, binomial(n, 0.12), n).p < 0.05) hits++ }
    val power = hits / 1000.0
    println("1000 A/B tests with a real 10% → 12% lift: power ${f(power, 3)}")
    check("power is 80% within sampling noise (0.76 to 0.84)", abs(power - 0.80) < 0.04)

    var peeked = 0
    repeat(4000) {
        var a = 0
        var b = 0
        var stopped = false
        for (look in 1..10) {
            val m = n / 10
            a += binomial(m, 0.10); b += binomial(m, 0.10)
            if (!stopped && analyse(a, look * m, b, look * m).p < 0.05) stopped = true
        }
        if (stopped) peeked++
    }
    println("4000 new A/A tests, each checked 10 times and stopped at the first p < 0.05: false-positive rate ${f(peeked / 4000.0, 3)}")
    check("peeking inflates the false-positive rate above 10%", peeked / 4000.0 > 0.10)
    println(if (failures == 0) "ALL PASS" else "$failures FAILED")
}
