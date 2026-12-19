fun main() {
    val f = { x: Double -> x * x }          // f'(1) is exactly 2
    val h = 1e-17
    println((f(1.0 + h) - f(1.0)) / h)      // forward difference
}
