// One gradient-descent step for y = w*x + b on mean squared error.
// d(MSE)/dw = (2/n) * sum(err * x),  d(MSE)/db = (2/n) * sum(err),  err = w*x + b - y
fun step(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double, lr: Double): Pair<Double, Double> {
    TODO("compute dw and db from the old w and b, then return (w - lr*dw, b - lr*db)")
}

fun fit(xs: DoubleArray, ys: DoubleArray, lr: Double, steps: Int): Pair<Double, Double> {
    TODO("start at (0.0, 0.0) and apply step() steps times")
}
