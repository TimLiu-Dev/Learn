// Forgets to divide each variance by its sample size: the interval is far too wide, so real differences look like noise.
import kotlin.math.sqrt

fun mean(xs: DoubleArray): Double = xs.sum() / xs.size

fun variance(xs: DoubleArray): Double {
    val m = mean(xs)
    return xs.sumOf { (it - m) * (it - m) } / (xs.size - 1)
}

// the variances of two independent means add, so their standard errors combine as a square root of a sum
fun diffCi(a: DoubleArray, b: DoubleArray): DoubleArray {
    val diff = mean(a) - mean(b)
    val half = 1.96 * sqrt(variance(a) + variance(b))
    return doubleArrayOf(diff - half, diff + half)
}

fun verdict(a: DoubleArray, b: DoubleArray): String {
    val (lo, hi) = diffCi(a, b)
    return when {
        lo > 0 -> "a slower"
        hi < 0 -> "a faster"
        else -> "no clear difference"
    }
}
