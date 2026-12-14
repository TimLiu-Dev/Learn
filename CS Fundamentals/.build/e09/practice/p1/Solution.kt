// One gradient-descent step for y = w*x + b on mean squared error.
// d(MSE)/dw = (2/n) * sum(err * x),  d(MSE)/db = (2/n) * sum(err),  err = w*x + b - y
fun step(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double, lr: Double): Pair<Double, Double> {
    var dw = 0.0
    var db = 0.0
    for (i in xs.indices) {
        val err = w * xs[i] + b - ys[i]
        dw += 2 * err * xs[i] / xs.size
        db += 2 * err / xs.size
    }
    // Both updates use the derivatives computed from the old (w, b).
    return Pair(w - lr * dw, b - lr * db)
}

fun fit(xs: DoubleArray, ys: DoubleArray, lr: Double, steps: Int): Pair<Double, Double> {
    var wb = Pair(0.0, 0.0)
    repeat(steps) { wb = step(xs, ys, wb.first, wb.second, lr) }
    return wb
}
