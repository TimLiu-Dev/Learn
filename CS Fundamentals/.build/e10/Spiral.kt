import java.util.Locale
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

// The same 2-H-1 network as Xor, with 16 hidden units.
const val H = 16

fun predict(t: DoubleArray, x: DoubleArray): Double {
    var z = t[4 * H]
    for (j in 0 until H) z += t[3 * H + j] * tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j])
    return 1 / (1 + exp(-z))
}

fun gradient(t: DoubleArray, xs: List<DoubleArray>, ys: IntArray): DoubleArray {
    val g = DoubleArray(t.size)
    for (i in xs.indices) {
        val x = xs[i]
        val h = DoubleArray(H) { j -> tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]) }
        var z = t[4 * H]
        for (j in 0 until H) z += t[3 * H + j] * h[j]
        val dz = (1 / (1 + exp(-z)) - ys[i]) / xs.size
        g[4 * H] += dz
        for (j in 0 until H) {
            g[3 * H + j] += dz * h[j]
            val da = dz * t[3 * H + j] * (1 - h[j] * h[j])
            g[2 * j] += da * x[0]
            g[2 * j + 1] += da * x[1]
            g[2 * H + j] += da
        }
    }
    return g
}

// Two interleaved spirals: class c winds from the centre, half a turn apart.
fun spirals(n: Int, rnd: Random, xs: MutableList<DoubleArray>, ys: MutableList<Int>) {
    for (i in 0 until n) {
        val c = i % 2
        val r = 0.1 + 0.9 * rnd.nextDouble()
        val angle = 3 * PI * r + c * PI + 0.3 * (rnd.nextDouble() - 0.5)
        xs += doubleArrayOf(r * sin(angle), r * cos(angle))
        ys += c
    }
}

fun accuracy(t: DoubleArray, xs: List<DoubleArray>, ys: List<Int>) =
    xs.indices.count { (predict(t, xs[it]) >= 0.5) == (ys[it] == 1) } / xs.size.toDouble()

fun main() {
    val rnd = Random(2)
    val trX = mutableListOf<DoubleArray>(); val trY = mutableListOf<Int>()
    val teX = mutableListOf<DoubleArray>(); val teY = mutableListOf<Int>()
    spirals(200, rnd, trX, trY)
    spirals(200, rnd, teX, teY)
    // Baseline: E09's logistic regression, a straight line through the plane.
    var w1 = 0.0; var w2 = 0.0; var b = 0.0
    repeat(3000) {
        var g1 = 0.0; var g2 = 0.0; var gb = 0.0
        for (i in trX.indices) {
            val err = 1 / (1 + exp(-(w1 * trX[i][0] + w2 * trX[i][1] + b))) - trY[i]
            g1 += err * trX[i][0] / trX.size; g2 += err * trX[i][1] / trX.size; gb += err / trX.size
        }
        w1 -= g1; w2 -= g2; b -= gb
    }
    val lineRight = teX.indices.count { (w1 * teX[it][0] + w2 * teX[it][1] + b >= 0) == (teY[it] == 1) }
    println(String.format(Locale.ROOT, "logistic regression: test accuracy %.3f", lineRight / teX.size.toDouble()))

    val t = DoubleArray(4 * H + 1) { if (it < 2 * H || it in 3 * H until 4 * H) 2 * rnd.nextDouble() - 1 else 0.0 }
    val ys = trY.toIntArray()
    for (step in 1..10000) {
        val g = gradient(t, trX, ys)
        for (i in t.indices) t[i] -= 1.0 * g[i]
        if (step in setOf(100, 1000, 3000, 10000)) println(String.format(Locale.ROOT,
            "step %4d: train accuracy %.3f  test accuracy %.3f", step, accuracy(t, trX, trY), accuracy(t, teX, teY)))
    }
    // The learned regions: '#' where the network says class 1, '.' for class 0.
    for (row in 0 until 13) {
        val y = 1 - row / 6.0
        println((0 until 33).joinToString("") { col -> if (predict(t, doubleArrayOf(-1 + col / 16.0, y)) >= 0.5) "#" else "." })
    }
}
