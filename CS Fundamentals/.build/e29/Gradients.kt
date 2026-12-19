import java.util.Locale
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

fun fmt(v: Double) = String.format(Locale.ROOT, "%.6f", v + 0.0)

// Central difference: the slope of the line through (x - h, f(x - h)) and (x + h, f(x + h)).
fun slope(f: (Double) -> Double, x: Double, h: Double) = (f(x + h) - f(x - h)) / (2 * h)

// Numerical gradient: nudge one coordinate at a time, keep the others fixed.
fun numGrad(f: (DoubleArray) -> Double, p: DoubleArray, h: Double = 1e-6) = DoubleArray(p.size) { i ->
    val up = p.copyOf().also { it[i] += h }
    val down = p.copyOf().also { it[i] -= h }
    (f(up) - f(down)) / (2 * h)
}

fun sigmoid(z: Double) = 1 / (1 + exp(-z))

fun main() {
    // 1. A derivative is a slope: f(x) = x^2 at x = 3 has slope 2x = 6.
    val sq = { t: Double -> t * t }
    for (h in doubleArrayOf(0.1, 0.001)) println("slope of x^2 at 3, h=$h: forward ${fmt((sq(3 + h) - sq(3.0)) / h)}  central ${fmt(slope(sq, 3.0, h))}")

    // 2. Partial derivatives and the gradient: f(x, y) = x^2 y + 3y, so grad f = (2xy, x^2 + 3).
    val f = { p: DoubleArray -> p[0] * p[0] * p[1] + 3 * p[1] }
    val p = doubleArrayOf(2.0, 1.0)
    val g = numGrad(f, p)
    println("grad f at (2, 1): by hand (4, 7), numerically (${fmt(g[0])}, ${fmt(g[1])})")

    // 3. The gradient is the steepest way up: try a small step of length 0.001 in 8 directions.
    val len = Math.hypot(g[0], g[1])
    println("direction (degrees)  rise in f   predicted grad·u * 0.001")
    for (deg in 0 until 360 step 45) {
        val u = doubleArrayOf(cos(Math.toRadians(deg.toDouble())), sin(Math.toRadians(deg.toDouble())))
        val rise = f(doubleArrayOf(p[0] + 0.001 * u[0], p[1] + 0.001 * u[1])) - f(p)
        println(String.format(Locale.ROOT, "%8d %18.6f %16.6f", deg, rise, 0.001 * (g[0] * u[0] + g[1] * u[1])))
    }
    println("gradient direction: ${fmt(Math.toDegrees(Math.atan2(g[1], g[0])))} degrees, rise ${fmt(f(doubleArrayOf(p[0] + 0.001 * g[0] / len, p[1] + 0.001 * g[1] / len)) - f(p))} ≈ 0.001 * |grad| = ${fmt(0.001 * len)}")

    // 4. The chain rule for one neuron: z = w·x + b, a = sigmoid(z), loss = (a - y)^2.
    //    dloss/dw = dloss/da * da/dz * dz/dw = 2(a - y) * a(1 - a) * x   (a vector, the same shape as w)
    val x = doubleArrayOf(1.0, 2.0, 3.0)
    val w = doubleArrayOf(0.5, -0.3, 0.8)
    val b = 0.1
    val y = 1.0
    val loss = { ww: DoubleArray -> val a = sigmoid(ww.indices.sumOf { ww[it] * x[it] } + b); (a - y) * (a - y) }
    val a = sigmoid(w.indices.sumOf { w[it] * x[it] } + b)
    val upstream = 2 * (a - y) * a * (1 - a)                    // one number: dloss/dz
    val byHand = DoubleArray(3) { upstream * x[it] }            // times dz/dw = x
    val numeric = numGrad(loss, w)
    println("chain rule: (${byHand.joinToString(", ") { fmt(it) }})")
    println("numerical:  (${numeric.joinToString(", ") { fmt(it) }})")
}
