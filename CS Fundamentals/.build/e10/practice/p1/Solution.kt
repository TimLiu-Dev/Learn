import kotlin.math.abs
import kotlin.math.max

// Centered finite differences: df/dx_i ≈ (f(x + h e_i) - f(x - h e_i)) / 2h
fun numericGradient(f: (DoubleArray) -> Double, x: DoubleArray, h: Double = 1e-5): DoubleArray {
    val g = DoubleArray(x.size)
    for (i in x.indices) {
        val saved = x[i]
        x[i] = saved + h
        val up = f(x)
        x[i] = saved - h
        val down = f(x)
        x[i] = saved                     // put it back, or later coordinates see a moved point
        g[i] = (up - down) / (2 * h)
    }
    return g
}

fun relativeError(a: Double, b: Double): Double {
    val scale = max(abs(a), abs(b))
    return if (scale == 0.0) 0.0 else abs(a - b) / scale
}
