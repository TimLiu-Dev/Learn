import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sqrt

data class Root(val x: Double, val steps: Int)

object Numerics {
    fun derivative(f: (Double) -> Double, x: Double, h: Double = 1e-5) = (f(x + h) - f(x - h)) / (2 * h)

    fun trapezoid(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
        val h = (b - a) / n
        var sum = (f(a) + f(b)) / 2
        for (i in 1 until n) sum += f(a + i * h)
        return sum * h
    }

    fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
        require(n > 0 && n % 2 == 0) { "Simpson needs an even number of strips, got $n" }
        val h = (b - a) / n
        var sum = f(a) + f(b)
        for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * f(a + i * h)
        return sum * h / 3
    }

    fun newton(f: (Double) -> Double, df: (Double) -> Double, x0: Double, maxSteps: Int = 50): Root {
        var x = x0
        for (step in 1..maxSteps) {
            val slope = df(x)
            if (slope == 0.0) throw ArithmeticException("flat tangent at x = $x")
            val dx = f(x) / slope
            x -= dx
            if (abs(dx) < 1e-12) return Root(x, step)
        }
        throw IllegalStateException("no convergence after $maxSteps steps")
    }

    // eˣ = 2ᵏ · eʳ with x = k·ln 2 + r and |r| ≤ ln2 / 2, then a short Taylor series for eʳ.
    fun exp(x: Double): Double {
        val k = Math.rint(x / LN2)
        val r = x - k * LN2
        var term = 1.0
        var sum = 1.0
        var n = 1
        while (abs(term) > 1e-17 * sum) { term *= r / n++; sum += term }
        return Math.scalb(sum, k.toInt())                       // times 2ᵏ, exactly
    }
    private val LN2 = ln(2.0)
}

fun e(x: Double) = String.format(Locale.ROOT, "%.2e", x)
fun o(x: Double) = String.format(Locale.ROOT, "%.2f", x)
var failures = 0
fun check(name: String, ok: Boolean) { println("${if (ok) "PASS" else "FAIL"} $name"); if (!ok) failures++ }

fun main() {
    println("Table 1. derivative of eˣ at 1 (exactly e)")
    println("   h        error      order")
    var prev = 0.0
    var order = 0.0
    for (k in 1..4) {
        val h = Math.pow(10.0, -k.toDouble())
        val err = abs(Numerics.derivative(::exp, 1.0, h) - Math.E)
        if (k > 1) order = log10(prev / err)
        println("   ${e(h)}  ${e(err)}  ${if (k > 1) o(order) else "-"}")
        prev = err
    }
    check("central difference is order 2", abs(order - 2) < 0.1)

    println("Table 2. ∫ 1/x over [1, 2] (exactly ln 2)")
    println("   n     trapezoid  order   Simpson    order")
    val f = { x: Double -> 1 / x }
    var pt = 0.0
    var ps = 0.0
    var ot = 0.0
    var os = 0.0
    var n = 2
    while (n <= 64) {
        val et = abs(Numerics.trapezoid(f, 1.0, 2.0, n) - ln(2.0))
        val es = abs(Numerics.simpson(f, 1.0, 2.0, n) - ln(2.0))
        if (n > 2) { ot = ln(pt / et) / ln(2.0); os = ln(ps / es) / ln(2.0) }
        println("   ${String.format(Locale.ROOT, "%3d", n)}   ${e(et)}   ${if (n > 2) o(ot) else "-   "}    ${e(es)}   ${if (n > 2) o(os) else "-"}")
        pt = et; ps = es; n *= 2
    }
    check("trapezoid is order 2", abs(ot - 2) < 0.1)
    check("Simpson is order 4", abs(os - 4) < 0.2)

    println("Table 3. Newton for √10 from 3")
    var x = 3.0
    for (step in 1..5) {
        x -= (x * x - 10) / (2 * x)
        println("   step $step   error ${e(abs(x - sqrt(10.0)))}")
    }
    val root = Numerics.newton({ it * it - 10 }, { 2 * it }, 3.0)
    check("newton finds √10 in ${root.steps} steps", abs(root.x - sqrt(10.0)) < 1e-15 && root.steps <= 6)

    println("Table 4. exp by range reduction + Taylor, relative error vs Math.exp")
    var worst = 0.0
    for (v in listOf(-20.0, -1.0, 0.5, 1.0, 10.0, 50.0, 700.0)) {
        val rel = abs(Numerics.exp(v) - exp(v)) / exp(v)
        if (abs(v) <= 50) worst = maxOf(worst, rel)
        println("   x = ${String.format(Locale.ROOT, "%6.1f", v)}   ${e(rel)}")
    }
    check("exp is within 1e-14 for |x| <= 50", worst < 1e-14)
    println(if (failures == 0) "ALL PASS" else "$failures FAILED")
}
