import java.util.Random

fun median(xs: DoubleArray): Double {
    val s = xs.sorted()
    val n = s.size
    return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2
}

// 95% percentile bootstrap interval for stat, as (low, high).
fun bootstrapCI(xs: DoubleArray, stat: (DoubleArray) -> Double, resamples: Int, rnd: Random): Pair<Double, Double> {
    TODO("resample with replacement, compute stat, sort, take the 2.5% and 97.5% positions")
}
