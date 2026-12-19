import java.util.Random

fun median(xs: DoubleArray): Double {
    val s = xs.sorted()
    val n = s.size
    return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2
}

// 95% percentile bootstrap interval for stat, as (low, high).
fun bootstrapCI(xs: DoubleArray, stat: (DoubleArray) -> Double, resamples: Int, rnd: Random): Pair<Double, Double> {
    val stats = DoubleArray(resamples) { stat(DoubleArray(xs.size) { xs[rnd.nextInt(xs.size)] }) }   // with replacement
    stats.sort()
    return stats[(0.025 * resamples).toInt()] to stats[(0.975 * resamples).toInt() - 1]
}
