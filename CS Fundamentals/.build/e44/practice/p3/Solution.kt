import kotlin.math.sqrt

fun cov(xs: DoubleArray): Double {
    val m = xs.average()
    return sqrt(xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)) / m
}

fun steadyStart(times: DoubleArray, k: Int, threshold: Double): Int {
    for (start in 0..times.size - k)
        if (cov(times.copyOfRange(start, start + k)) < threshold) return start
    return -1
}
