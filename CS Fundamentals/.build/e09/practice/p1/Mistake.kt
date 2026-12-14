// Updates w first, then computes db with the NEW w: not a simultaneous update.
fun step(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double, lr: Double): Pair<Double, Double> {
    var dw = 0.0
    for (i in xs.indices) dw += 2 * (w * xs[i] + b - ys[i]) * xs[i] / xs.size
    val newW = w - lr * dw
    var db = 0.0
    for (i in xs.indices) db += 2 * (newW * xs[i] + b - ys[i]) / xs.size
    return Pair(newW, b - lr * db)
}

fun fit(xs: DoubleArray, ys: DoubleArray, lr: Double, steps: Int): Pair<Double, Double> {
    var wb = Pair(0.0, 0.0)
    repeat(steps) { wb = step(xs, ys, wb.first, wb.second, lr) }
    return wb
}
