import java.util.Locale
import java.util.Random

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

// Mean squared error of the line y = w*x + b over the data.
fun mse(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double): Double {
    var sum = 0.0
    for (i in xs.indices) {
        val err = w * xs[i] + b - ys[i]
        sum += err * err
    }
    return sum / xs.size
}

fun main() {
    // 20 points on y = 3x + 2, plus noise in [-1, 1). Same seed, same data in Java.
    val rnd = Random(42)
    val xs = DoubleArray(20) { it * 0.5 }
    val ys = DoubleArray(20) { 3 * xs[it] + 2 + (rnd.nextDouble() * 2 - 1) }

    // Closed form for one feature: w = cov(x, y) / var(x), b = mean(y) - w * mean(x)
    val mx = xs.average()
    val my = ys.average()
    var cov = 0.0
    var varX = 0.0
    for (i in xs.indices) {
        cov += (xs[i] - mx) * (ys[i] - my)
        varX += (xs[i] - mx) * (xs[i] - mx)
    }
    val wStar = cov / varX
    val bStar = my - wStar * mx
    println("closed form: w=${f(wStar)} b=${f(bStar)} mse=${f(mse(xs, ys, wStar, bStar))}")

    // Gradient descent: start at 0, step against the gradient of the MSE.
    var w = 0.0
    var b = 0.0
    val lr = 0.02
    val n = xs.size
    for (step in 0..2000) {
        if (step in setOf(0, 1, 10, 100, 1000, 2000)) {
            println("step ${step.toString().padStart(4)}: w=${f(w)} b=${f(b)} mse=${f(mse(xs, ys, w, b))}")
        }
        var dw = 0.0
        var db = 0.0
        for (i in xs.indices) {
            val err = w * xs[i] + b - ys[i]   // prediction minus truth
            dw += 2 * err * xs[i] / n         // d(MSE)/dw
            db += 2 * err / n                 // d(MSE)/db
        }
        w -= lr * dw
        b -= lr * db
    }
}
