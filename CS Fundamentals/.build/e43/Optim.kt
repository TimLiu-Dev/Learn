import java.util.Locale
import java.util.Random
import kotlin.math.sqrt

// y = 3*x1 + 5*x2 + noise, where x1 is 100 times larger than x2: a long, narrow valley
val rnd = Random(1)
val n = 1000
val x1 = DoubleArray(n) { 10 * rnd.nextGaussian() }
val x2 = DoubleArray(n) { 0.1 * rnd.nextGaussian() }
val y = DoubleArray(n) { 3 * x1[it] + 5 * x2[it] + 0.1 * rnd.nextGaussian() }

fun loss(w: DoubleArray): Double {
    var s = 0.0
    for (i in 0 until n) { val e = w[0] * x1[i] + w[1] * x2[i] - y[i]; s += e * e }
    return s / n
}

// gradient of the mean squared error on one minibatch of example indices
fun grad(w: DoubleArray, batch: IntArray): DoubleArray {
    val g = DoubleArray(2)
    for (i in batch) {
        val e = w[0] * x1[i] + w[1] * x2[i] - y[i]
        g[0] += 2 * e * x1[i] / batch.size; g[1] += 2 * e * x2[i] / batch.size
    }
    return g
}

fun run(name: String, adam: Boolean, lr: Double, batchSize: Int) {
    val w = DoubleArray(2); val m = DoubleArray(2); val v = DoubleArray(2)
    val pick = Random(2)
    val report = StringBuilder()
    for (t in 1..1000) {
        val batch = if (batchSize == n) IntArray(n) { it } else IntArray(batchSize) { pick.nextInt(n) }
        val g = grad(w, batch)
        for (j in 0..1) {
            if (!adam) { w[j] -= lr * g[j]; continue }
            m[j] = 0.9 * m[j] + 0.1 * g[j]                                     // running mean of the gradient
            v[j] = 0.999 * v[j] + 0.001 * g[j] * g[j]                         // running mean of its square
            val mHat = m[j] / (1 - Math.pow(0.9, t.toDouble())); val vHat = v[j] / (1 - Math.pow(0.999, t.toDouble()))
            w[j] -= lr * mHat / (sqrt(vHat) + 1e-8)                            // a step of about lr, per weight
        }
        if (t == 10 || t == 100 || t == 1000) report.append(String.format(Locale.ROOT, "%11.4g", loss(w)))
    }
    println(String.format(Locale.ROOT, "%-5s lr %-6s batch %4d |%s | w = %.3f, %.3f", name, lr, batchSize, report, w[0], w[1]))
}

fun main() {
    println("                               loss after 10, 100, 1000 steps")
    run("SGD", false, 0.005, 32)
    run("SGD", false, 0.011, 32)
    run("Adam", true, 0.05, 32)
    run("Adam", true, 0.05, 1)
    run("Adam", true, 0.05, 1000)
}
