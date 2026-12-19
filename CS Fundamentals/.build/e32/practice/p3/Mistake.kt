// Uses the 0-based index q * n, one rank too high.
fun percentile(xs: DoubleArray, q: Double): Double {
    val sorted = xs.sortedArray()
    return sorted[minOf((q * sorted.size).toInt(), sorted.size - 1)]
}

fun meetsSlo(xs: DoubleArray, q: Double, limitMs: Double) = percentile(xs, q) <= limitMs
