import java.util.Random

fun exponential(rnd: Random, rate: Double): Double {
    TODO("-ln(1 - U) / rate")
}

// Trials up to and including the first success.
fun geometric(rnd: Random, p: Double): Int {
    TODO("count trials until rnd.nextDouble() < p")
}

// Sample mean and sample variance (divide by n - 1).
fun meanAndVariance(xs: DoubleArray): Pair<Double, Double> {
    TODO("mean first, then the average squared distance from it")
}
