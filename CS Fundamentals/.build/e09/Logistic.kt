import java.util.Locale
import java.util.Random
import kotlin.math.exp
import kotlin.math.ln

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

fun sigmoid(z: Double) = 1 / (1 + exp(-z))

// Log loss (binary cross-entropy): -[y ln p + (1 - y) ln(1 - p)], averaged.
fun logLoss(p: DoubleArray, y: IntArray): Double {
    var sum = 0.0
    for (i in p.indices) sum -= if (y[i] == 1) ln(p[i]) else ln(1 - p[i])
    return sum / p.size
}

fun main() {
    // 200 points with 2 features. Positives (30%) sit around (2, 2), negatives around (0, 0),
    // with uniform noise of +-2 on each feature, so the two clouds overlap.
    val rnd = Random(48)
    val n = 200
    val y = IntArray(n)
    val x1 = DoubleArray(n)
    val x2 = DoubleArray(n)
    for (i in 0 until n) {
        y[i] = if (rnd.nextDouble() < 0.3) 1 else 0
        val c = if (y[i] == 1) 2.0 else 0.0
        x1[i] = c + 4 * (rnd.nextDouble() - 0.5)
        x2[i] = c + 4 * (rnd.nextDouble() - 0.5)
    }

    var w1 = 0.0
    var w2 = 0.0
    var b = 0.0
    val lr = 0.5
    val p = DoubleArray(n)
    for (step in 0..1000) {
        for (i in 0 until n) p[i] = sigmoid(w1 * x1[i] + w2 * x2[i] + b)
        if (step in setOf(0, 10, 100, 1000)) println("step ${step.toString().padStart(4)}: log loss ${f(logLoss(p, y))}")
        // The gradient of log loss has the same shape as linear regression's: (p - y) * x
        var g1 = 0.0
        var g2 = 0.0
        var gb = 0.0
        for (i in 0 until n) {
            val err = p[i] - y[i]
            g1 += err * x1[i] / n
            g2 += err * x2[i] / n
            gb += err / n
        }
        w1 -= lr * g1
        w2 -= lr * g2
        b -= lr * gb
    }
    println("w1=${f(w1)} w2=${f(w2)} b=${f(b)}")

    println("threshold  TP  FP  FN   TN  precision  recall  F1")
    for (t in listOf(0.1, 0.3, 0.5, 0.7, 0.9)) {
        var tp = 0; var fp = 0; var fn = 0; var tn = 0
        for (i in 0 until n) {
            val predicted = p[i] >= t
            when {
                predicted && y[i] == 1 -> tp++
                predicted -> fp++
                y[i] == 1 -> fn++
                else -> tn++
            }
        }
        val precision = tp.toDouble() / (tp + fp)
        val recall = tp.toDouble() / (tp + fn)
        val f1 = 2 * precision * recall / (precision + recall)
        println(String.format(Locale.ROOT, "%-9.1f %3d %3d %3d  %3d  %-9.3f  %-6.3f  %.3f", t, tp, fp, fn, tn, precision, recall, f1))
    }
}
