import java.util.Random

fun median(xs: DoubleArray): Double {
    val s = xs.sorted()
    val n = s.size
    return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2
}

// Resamples WITHOUT replacement: every "resample" is a shuffle of the same data.
fun bootstrapCI(xs: DoubleArray, stat: (DoubleArray) -> Double, resamples: Int, rnd: Random): Pair<Double, Double> {
    val stats = DoubleArray(resamples) { stat(xs.toList().shuffled(rnd).toDoubleArray()) }
    stats.sort()
    return stats[(0.025 * resamples).toInt()] to stats[(0.975 * resamples).toInt() - 1]
}
