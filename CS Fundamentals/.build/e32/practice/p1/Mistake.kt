import java.util.Random
import kotlin.math.ln

fun exponential(rnd: Random, rate: Double): Double = -ln(1 - rnd.nextDouble()) / rate

// Counts the failures before the first success, not the trials.
fun geometric(rnd: Random, p: Double): Int {
    var k = 0
    while (rnd.nextDouble() >= p) k++
    return k
}

fun meanAndVariance(xs: DoubleArray): Pair<Double, Double> {
    val m = xs.average()
    return m to xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)
}
