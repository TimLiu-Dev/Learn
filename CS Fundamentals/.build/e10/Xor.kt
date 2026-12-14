import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.tanh

// A 2-H-1 network: h = tanh(W1 x + b1), p = sigmoid(w2 . h + b2).
// All parameters live in one flat array:
// W1[j][k] = t[2j + k], b1[j] = t[2H + j], w2[j] = t[3H + j], b2 = t[4H]
const val H = 4

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

fun predict(t: DoubleArray, x: DoubleArray): Double {
    var z = t[4 * H]
    for (j in 0 until H) z += t[3 * H + j] * tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j])
    return 1 / (1 + exp(-z))
}

fun loss(t: DoubleArray, xs: List<DoubleArray>, ys: IntArray): Double =
    xs.indices.sumOf { val p = predict(t, xs[it]); if (ys[it] == 1) -ln(p) else -ln(1 - p) } / xs.size

// Backpropagation: run forward, keep h, then walk backwards multiplying local derivatives.
fun gradient(t: DoubleArray, xs: List<DoubleArray>, ys: IntArray, forgetTanh: Boolean = false): DoubleArray {
    val g = DoubleArray(t.size)
    for (i in xs.indices) {
        val x = xs[i]
        val h = DoubleArray(H) { j -> tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]) }
        var z = t[4 * H]
        for (j in 0 until H) z += t[3 * H + j] * h[j]
        val p = 1 / (1 + exp(-z))
        val dz = (p - ys[i]) / xs.size                 // log loss + sigmoid, as in E09
        g[4 * H] += dz                                 // d/d b2
        for (j in 0 until H) {
            g[3 * H + j] += dz * h[j]                  // d/d w2[j]
            val dh = dz * t[3 * H + j]                 // flows back into h[j]
            val da = if (forgetTanh) dh else dh * (1 - h[j] * h[j])   // tanh'(a) = 1 - tanh(a)^2
            g[2 * j] += da * x[0]                      // d/d W1[j][0]
            g[2 * j + 1] += da * x[1]                  // d/d W1[j][1]
            g[2 * H + j] += da                         // d/d b1[j]
        }
    }
    return g
}

// Centered finite differences: (L(t + h) - L(t - h)) / 2h for every parameter.
fun maxRelativeError(t: DoubleArray, xs: List<DoubleArray>, ys: IntArray, analytic: DoubleArray): Double {
    var worst = 0.0
    for (i in t.indices) {
        val saved = t[i]
        t[i] = saved + 1e-5; val up = loss(t, xs, ys)
        t[i] = saved - 1e-5; val down = loss(t, xs, ys)
        t[i] = saved
        val numeric = (up - down) / 2e-5
        worst = max(worst, abs(analytic[i] - numeric) / max(1e-12, max(abs(analytic[i]), abs(numeric))))
    }
    return worst
}

fun main() {
    val xs = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(0.0, 1.0), doubleArrayOf(1.0, 0.0), doubleArrayOf(1.0, 1.0))
    val ys = intArrayOf(0, 1, 1, 0)                    // XOR
    val rnd = Random(10)
    val t = DoubleArray(4 * H + 1) { if (it < 2 * H || it in 3 * H until 4 * H) 2 * rnd.nextDouble() - 1 else 0.0 }

    // First, a straight line (E09's logistic regression) on the same four points.
    var w1 = 0.0; var w2 = 0.0; var b = 0.0
    repeat(3000) {
        var g1 = 0.0; var g2 = 0.0; var gb = 0.0
        for (i in xs.indices) {
            val err = 1 / (1 + exp(-(w1 * xs[i][0] + w2 * xs[i][1] + b))) - ys[i]
            g1 += err * xs[i][0] / 4; g2 += err * xs[i][1] / 4; gb += err / 4
        }
        w1 -= g1; w2 -= g2; b -= gb
    }
    val linear = xs.indices.sumOf { val p = 1 / (1 + exp(-(w1 * xs[it][0] + w2 * xs[it][1] + b))); if (ys[it] == 1) -ln(p) else -ln(1 - p) } / 4
    println("logistic regression after 3000 steps: loss ${f(linear)}")

    println("gradient check, max relative error: backprop ${String.format(Locale.ROOT, "%.1e", maxRelativeError(t, xs, ys, gradient(t, xs, ys)))}" +
        ", without tanh' ${String.format(Locale.ROOT, "%.1e", maxRelativeError(t, xs, ys, gradient(t, xs, ys, forgetTanh = true)))}")

    for (step in 0..3000) {
        if (step in setOf(0, 100, 1000, 3000)) println("step ${step.toString().padStart(4)}: loss ${f(loss(t, xs, ys))}")
        val g = gradient(t, xs, ys)
        for (i in t.indices) t[i] -= 1.0 * g[i]
    }
    for (i in xs.indices) println("${xs[i][0].toInt()} xor ${xs[i][1].toInt()} -> ${f(predict(t, xs[i]))}")
}
