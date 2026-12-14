import java.util.Locale
import java.util.Random
import kotlin.math.sqrt

fun f(x: Double) = String.format(Locale.ROOT, "%.4f", x)

fun mse(xs: DoubleArray, ys: DoubleArray, w: Double, b: Double): Double {
    var sum = 0.0
    for (i in xs.indices) { val e = w * xs[i] + b - ys[i]; sum += e * e }
    return sum / xs.size
}

// Gradient descent from (0, 0); returns the final (w, b).
fun descend(xs: DoubleArray, ys: DoubleArray, lr: Double, steps: Int): DoubleArray {
    var w = 0.0
    var b = 0.0
    repeat(steps) {
        var dw = 0.0
        var db = 0.0
        for (i in xs.indices) {
            val err = w * xs[i] + b - ys[i]
            dw += 2 * err * xs[i] / xs.size
            db += 2 * err / xs.size
        }
        w -= lr * dw
        b -= lr * db
    }
    return doubleArrayOf(w, b)
}

fun main() {
    // 30 homes: size in square feet (600..3000), price in $1000s = 0.15 * size + 50 + noise
    val rnd = Random(7)
    val size = DoubleArray(30) { 600 + 2400 * rnd.nextDouble() }
    val price = DoubleArray(30) { 0.15 * size[it] + 50 + 40 * (rnd.nextDouble() - 0.5) }

    // Raw feature: any learning rate above about 2.6e-7 blows up, so b barely moves.
    val raw = descend(size, price, 2e-7, 10_000)
    println("raw,    lr=2e-7, 10000 steps: w=${f(raw[0])} b=${f(raw[1])} mse=${f(mse(size, price, raw[0], raw[1]))}")

    // Z-score scaling: z = (x - mean) / sd, with mean and sd from the training data.
    val mean = size.average()
    val sd = sqrt(size.sumOf { (it - mean) * (it - mean) } / size.size)
    val z = DoubleArray(30) { (size[it] - mean) / sd }
    val scaled = descend(z, price, 0.1, 100)
    // Undo the scaling to read the weights in the original units.
    val w = scaled[0] / sd
    val b = scaled[1] - scaled[0] * mean / sd
    println("scaled, lr=0.1,  100 steps:   w=${f(w)} b=${f(b)} mse=${f(mse(size, price, w, b))}")
    println("mean=${f(mean)} sd=${f(sd)}")
}
