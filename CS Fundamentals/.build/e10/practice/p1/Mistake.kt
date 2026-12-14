import kotlin.math.abs
import kotlin.math.max

// Forgets to restore x[i], so every later coordinate is measured at a shifted point.
fun numericGradient(f: (DoubleArray) -> Double, x: DoubleArray, h: Double = 1e-5): DoubleArray {
    val g = DoubleArray(x.size)
    for (i in x.indices) {
        val saved = x[i]
        x[i] = saved + h
        val up = f(x)
        x[i] = saved - h
        val down = f(x)
        g[i] = (up - down) / (2 * h)
    }
    return g
}

fun relativeError(a: Double, b: Double): Double {
    val scale = max(abs(a), abs(b))
    return if (scale == 0.0) 0.0 else abs(a - b) / scale
}
