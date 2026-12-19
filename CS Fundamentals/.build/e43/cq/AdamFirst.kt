import java.util.Locale
import kotlin.math.sqrt

// Adam's first step (t = 1, m and v start at 0) for one weight with gradient g
fun firstStep(g: Double, lr: Double = 0.01): Double {
    val m = 0.1 * g
    val v = 0.001 * g * g
    val mHat = m / (1 - 0.9)
    val vHat = v / (1 - 0.999)
    return lr * mHat / (sqrt(vHat) + 1e-8)
}

fun main() {
    println(String.format(Locale.ROOT, "%.4f %.4f", firstStep(0.001), firstStep(1000.0)))
}
