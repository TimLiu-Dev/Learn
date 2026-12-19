import kotlin.math.exp

fun sigmoid(z: Double) = 1 / (1 + exp(-z))
fun dot(a: DoubleArray, b: DoubleArray) = a.indices.sumOf { a[it] * b[it] }

// Central differences, one coordinate at a time. Must not change p.
fun numericGradient(f: (DoubleArray) -> Double, p: DoubleArray, h: Double = 1e-6): DoubleArray =
    DoubleArray(p.size) { i ->
        val up = p.copyOf().also { it[i] += h }
        val down = p.copyOf().also { it[i] -= h }
        (f(up) - f(down)) / (2 * h)
    }

// Loss = (sigmoid(w·x + b) - y)^2. Returns [dL/dw_0, ..., dL/dw_(n-1), dL/db].
fun neuronGrad(w: DoubleArray, b: Double, x: DoubleArray, y: Double): DoubleArray {
    val a = sigmoid(dot(w, x) + b)                              // forward
    val dz = 2 * (a - y)                                        // BUG: the sigmoid's slope a(1 - a) is missing
    return DoubleArray(w.size + 1) { if (it < w.size) dz * x[it] else dz }  // dz/dw_i = x_i, dz/db = 1
}
