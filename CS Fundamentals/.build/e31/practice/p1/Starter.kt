import kotlin.math.pow

fun central(f: (Double) -> Double, x: Double, h: Double): Double {
    TODO("(f(x + h) - f(x - h)) / (2 * h)")
}

// The h in 1e-1, 1e-2, ..., 1e-12 whose central slope is closest to df(x).
fun bestStep(f: (Double) -> Double, df: (Double) -> Double, x: Double): Double {
    TODO("try each 10.0.pow(-k) and keep the one with the smallest error")
}
