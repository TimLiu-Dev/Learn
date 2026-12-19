import java.util.Locale
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

// n strips of width h over [a, b]; each rule adds up f at chosen points times a weight.
fun left(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    val h = (b - a) / n
    var sum = 0.0
    for (i in 0 until n) sum += f(a + i * h)                 // left edge of each strip
    return sum * h
}

fun midpoint(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    val h = (b - a) / n
    var sum = 0.0
    for (i in 0 until n) sum += f(a + (i + 0.5) * h)         // middle of each strip
    return sum * h
}

fun trapezoid(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    val h = (b - a) / n
    var sum = (f(a) + f(b)) / 2                               // ends count half
    for (i in 1 until n) sum += f(a + i * h)
    return sum * h
}

fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    require(n % 2 == 0) { "Simpson needs an even number of strips, got $n" }
    val h = (b - a) / n
    var sum = f(a) + f(b)
    for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * f(a + i * h)   // 1 4 2 4 2 … 4 1
    return sum * h / 3
}

fun e(x: Double) = String.format(Locale.ROOT, "%.2e", x)
fun r(x: Double) = String.format(Locale.ROOT, "%5.1f", x)

fun main() {
    println("Error of each rule for ∫ eˣ dx over [0, 1] (exactly e − 1), and how much it shrank when n grew 4×")
    println("   n     left            midpoint        trapezoid       Simpson")
    val rules = listOf(::left, ::midpoint, ::trapezoid, ::simpson)
    var previous = DoubleArray(4)
    var n = 4
    while (n <= 1024) {
        val row = StringBuilder(String.format(Locale.ROOT, "%5d", n))
        for ((k, rule) in rules.withIndex()) {
            val err = abs(rule(::exp, 0.0, 1.0, n) - (E - 1))
            row.append("  ").append(e(err)).append(if (n > 4) " ×" + r(previous[k] / err) else "       ")
            previous[k] = err
        }
        println(row)
        n *= 4
    }
    println("Simpson with just 2 strips on x³ over [0, 2]: ${simpson({ it * it * it }, 0.0, 2.0, 2)}   (exact: 4)")
    println("Accumulating cos from 0 to x gives sin x (the fundamental theorem):")
    for (x in listOf(0.5, 1.0, 2.0)) println("   x = $x   area = ${String.format(Locale.ROOT, "%.8f", simpson(::cos, 0.0, x, 100))}   sin x = ${String.format(Locale.ROOT, "%.8f", sin(x))}")
}
