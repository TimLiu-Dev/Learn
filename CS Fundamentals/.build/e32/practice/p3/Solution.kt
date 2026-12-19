import kotlin.math.ceil

// Nearest rank: the value at 1-based rank ceil(q * n) of the sorted data.
fun percentile(xs: DoubleArray, q: Double): Double {
    require(xs.isNotEmpty() && q in 0.0..1.0) { "need data and 0 <= q <= 1" }
    val sorted = xs.sortedArray()                       // a copy: the caller's array keeps its order
    val rank = maxOf(1, ceil(q * sorted.size).toInt())
    return sorted[rank - 1]
}

fun meetsSlo(xs: DoubleArray, q: Double, limitMs: Double) = percentile(xs, q) <= limitMs
