import kotlin.math.exp

fun sigmoid(z: Double) = 1 / (1 + exp(-z))
fun dot(a: DoubleArray, b: DoubleArray) = a.indices.sumOf { a[it] * b[it] }

// Central differences, one coordinate at a time. Must not change p.
fun numericGradient(f: (DoubleArray) -> Double, p: DoubleArray, h: Double = 1e-6): DoubleArray {
    TODO("(f(p + h e_i) - f(p - h e_i)) / (2h) for each i")
}

// Loss = (sigmoid(w·x + b) - y)^2. Returns [dL/dw_0, ..., dL/dw_(n-1), dL/db].
fun neuronGrad(w: DoubleArray, b: Double, x: DoubleArray, y: Double): DoubleArray {
    TODO("forward: z, a. backward: dL/da * da/dz * dz/dw")
}
