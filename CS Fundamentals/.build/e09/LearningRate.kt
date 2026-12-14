import java.util.Locale
import java.util.Random

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

fun mse(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double): Double {
    var sum = 0.0
    for (i in xs.indices) { val e = w * xs[i] + b - ys[i]; sum += e * e }
    return sum / xs.size
}

// Run plain gradient descent and report the loss after each checkpoint.
fun descend(xs: DoubleArray, ys: DoubleArray, lr: Double, checkpoints: List<Int>): List<Double> {
    var w = 0.0
    var b = 0.0
    val losses = mutableListOf<Double>()
    for (step in 1..checkpoints.last()) {
        var dw = 0.0
        var db = 0.0
        for (i in xs.indices) {
            val err = w * xs[i] + b - ys[i]
            dw += 2 * err * xs[i] / xs.size
            db += 2 * err / xs.size
        }
        w -= lr * dw
        b -= lr * db
        if (step in checkpoints) losses += mse(xs, ys, w, b)
    }
    return losses
}

fun main() {
    val rnd = Random(42)                       // the same 20 points as GradientDescent
    val xs = DoubleArray(20) { it * 0.5 }
    val ys = DoubleArray(20) { 3 * xs[it] + 2 + (rnd.nextDouble() * 2 - 1) }
    val checkpoints = listOf(10, 100, 1000)
    println("learning rate   mse@10        mse@100       mse@1000")
    for (lr in listOf(0.0001, 0.001, 0.01, 0.03, 0.035)) {
        val cells = descend(xs, ys, lr, checkpoints).joinToString("") {
            String.format(Locale.ROOT, "%-14.4g", it)
        }
        println(String.format(Locale.ROOT, "%-15s %s", lr.toString(), cells).trimEnd())
    }
}
