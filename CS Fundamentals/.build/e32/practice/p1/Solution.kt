import java.util.Random
import kotlin.math.ln

fun exponential(rnd: Random, rate: Double): Double = -ln(1 - rnd.nextDouble()) / rate   // 1 - U is never 0

// Trials up to and including the first success.
fun geometric(rnd: Random, p: Double): Int {
    var k = 1
    while (rnd.nextDouble() >= p) k++
    return k
}

// Sample mean and sample variance (divide by n - 1).
fun meanAndVariance(xs: DoubleArray): Pair<Double, Double> {
    val m = xs.average()
    return m to xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)
}
