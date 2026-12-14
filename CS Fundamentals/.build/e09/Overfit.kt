import java.util.Locale
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

class Data(val x: DoubleArray, val y: DoubleArray)

fun features(x: Double, degree: Int) = DoubleArray(degree + 1) { p -> Math.pow(x, p.toDouble()) }

fun predict(w: DoubleArray, x: Double) = w.indices.sumOf { w[it] * Math.pow(x, it.toDouble()) }

fun mse(w: DoubleArray, d: Data) = d.x.indices.sumOf { val e = predict(w, d.x[it]) - d.y[it]; e * e } / d.x.size

// Least squares with an L2 penalty: solve (X^T X / n + lambda * I) w = X^T y / n.
// The bias w[0] is not penalised. Gaussian elimination with partial pivoting.
fun fit(d: Data, degree: Int, lambda: Double): DoubleArray {
    val k = degree + 1
    val n = d.x.size
    val a = Array(k) { DoubleArray(k + 1) }          // augmented matrix [A | rhs]
    for (i in 0 until n) {
        val phi = features(d.x[i], degree)
        for (r in 0 until k) {
            for (c in 0 until k) a[r][c] += phi[r] * phi[c] / n
            a[r][k] += phi[r] * d.y[i] / n
        }
    }
    for (r in 1 until k) a[r][r] += lambda
    for (col in 0 until k) {
        val pivot = (col until k).maxBy { abs(a[it][col]) }
        val tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp
        for (r in col + 1 until k) {
            val m = a[r][col] / a[col][col]
            for (c in col..k) a[r][c] -= m * a[col][c]
        }
    }
    val w = DoubleArray(k)
    for (r in k - 1 downTo 0) {
        var s = a[r][k]
        for (c in r + 1 until k) s -= a[r][c] * w[c]
        w[r] = s / a[r][r]
    }
    return w
}

fun main() {
    // 30 noisy samples of sin(pi x) on [-1, 1], already in random order, split 10 / 10 / 10.
    val rnd = Random(3)
    val xs = DoubleArray(30) { 2 * rnd.nextDouble() - 1 }
    val ys = DoubleArray(30) { sin(PI * xs[it]) + 0.6 * (rnd.nextDouble() - 0.5) }
    fun slice(from: Int) = Data(xs.copyOfRange(from, from + 10), ys.copyOfRange(from, from + 10))
    val train = slice(0)
    val valid = slice(10)
    val test = slice(20)

    println("degree  train mse  valid mse")
    for (degree in listOf(1, 3, 5, 9)) {
        val w = fit(train, degree, 0.0)
        println(String.format(Locale.ROOT, "%-7d %-10s %s", degree, f(mse(w, train)), f(mse(w, valid))))
    }

    println("degree 9 with L2: lambda  train mse  valid mse  sum of w^2")
    for (lambda in listOf(0.0, 1e-6, 1e-4, 1e-2, 1.0)) {
        val w = fit(train, 9, lambda)
        val norm = (1 until w.size).sumOf { w[it] * w[it] }
        println(String.format(Locale.ROOT, "%-24s %-10s %-10s %.1f", lambda.toString(), f(mse(w, train)), f(mse(w, valid)), norm))
    }

    // Pick the lambda with the lowest validation error, then touch the test set exactly once.
    val best = listOf(0.0, 1e-6, 1e-4, 1e-2, 1.0).minBy { mse(fit(train, 9, it), valid) }
    println("chosen lambda=$best  test mse=${f(mse(fit(train, 9, best), test))}")

    // Data leakage: half the validation rows are copies of training rows (a merged export
    // listed some rows twice, and the split was done after merging).
    val leakyValid = Data(DoubleArray(10) { if (it < 5) valid.x[it] else train.x[it] },
                          DoubleArray(10) { if (it < 5) valid.y[it] else train.y[it] })
    println("degree  clean valid  leaky valid  test")
    for (degree in listOf(1, 3, 5, 9)) {
        val w = fit(train, degree, 1e-6)
        println(String.format(Locale.ROOT, "%-7d %-12s %-12s %s", degree, f(mse(w, valid)), f(mse(w, leakyValid)), f(mse(w, test))))
    }
}
