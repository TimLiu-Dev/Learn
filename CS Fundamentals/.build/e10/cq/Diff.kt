import java.util.Locale

fun main() {
    val f = { x: Double -> x * x * x }        // f'(1) = 3 exactly
    val h = 0.1
    val forward = (f(1 + h) - f(1.0)) / h
    val centered = (f(1 + h) - f(1 - h)) / (2 * h)
    println(String.format(Locale.ROOT, "%.3f %.3f", forward, centered))
}
