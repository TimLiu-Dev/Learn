import java.util.Locale
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// Slope of the secant line from x to x + h: rise over run.
fun forward(f: (Double) -> Double, x: Double, h: Double) = (f(x + h) - f(x)) / h
// Symmetric version: from x - h to x + h.
fun central(f: (Double) -> Double, x: Double, h: Double) = (f(x + h) - f(x - h)) / (2 * h)

fun f4(x: Double) = String.format(Locale.ROOT, "%9.6f", x)
fun e3(x: Double) = String.format(Locale.ROOT, "%.1e", x)

fun main() {
    println("1. The slope of x² at x = 3, as h shrinks")
    for (h in listOf(1.0, 0.1, 0.01, 0.001)) println("   h = ${f4(h)}   secant slope = ${f4(forward({ it * it }, 3.0, h))}")

    println("2. The rules, checked against a numerical slope (central, h = 1e-5)")
    val rules = listOf(
        Triple("power:   (x³)' = 3x² at 2", { x: Double -> x.pow(3) }, 3 * 2.0 * 2.0),
        Triple("product: (x·sin x)' = sin x + x·cos x at 1", { x: Double -> x * sin(x) }, sin(1.0) + cos(1.0)),
        Triple("chain:   (sin(x²))' = cos(x²)·2x at 1.5", { x: Double -> sin(x * x) }, cos(1.5 * 1.5) * 2 * 1.5),
    )
    val at = listOf(2.0, 1.0, 1.5)
    for ((i, r) in rules.withIndex()) {
        val (name, f, exact) = r
        println("   rule ${f4(exact)}   numerical ${f4(central(f, at[i], 1e-5))}   $name")
    }

    println("3. Error of each formula for sin'(1) = cos(1)")
    println("   h        forward    central")
    var h = 1e-1
    while (h > 1e-14) {
        val ef = Math.abs(forward(::sin, 1.0, h) - cos(1.0))
        val ec = Math.abs(central(::sin, 1.0, h) - cos(1.0))
        println("   ${e3(h)}  ${e3(ef)}    ${e3(ec)}")
        h /= 10
    }
    println("4. (1.0 + 1e-17) - 1.0 = ${1.0 + 1e-17 - 1.0}")
}
