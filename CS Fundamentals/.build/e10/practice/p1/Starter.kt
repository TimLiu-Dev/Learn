// Centered finite differences: df/dx_i ≈ (f(x + h e_i) - f(x - h e_i)) / 2h
fun numericGradient(f: (DoubleArray) -> Double, x: DoubleArray, h: Double = 1e-5): DoubleArray {
    TODO("for each i: save x[i], evaluate f at x[i] + h and x[i] - h, restore x[i]")
}

fun relativeError(a: Double, b: Double): Double {
    TODO("|a - b| / max(|a|, |b|), or 0.0 when both are 0")
}
