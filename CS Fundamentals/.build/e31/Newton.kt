import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

fun e(x: Double) = String.format(Locale.ROOT, "%.1e", x)
fun d(x: Double) = String.format(Locale.ROOT, "%.15f", x)

fun main() {
    println("1. Newton for x² − 2 = 0 from x = 1: x ← x − (x² − 2) / 2x")
    var x = 1.0
    for (k in 1..6) {
        x -= (x * x - 2) / (2 * x)
        println("   step $k   x = ${d(x)}   error ${e(abs(x - sqrt(2.0)))}")
    }

    println("2. Newton for x³ − 2x + 2 = 0 from x = 0")
    x = 0.0
    val seen = StringBuilder("   x = 0.0")
    repeat(6) { x -= (x * x * x - 2 * x + 2) / (3 * x * x - 2); seen.append(", ").append(x) }
    println("$seen   (a cycle, never a root)")

    println("3. Minimise g(x) = x² + eˣ: where is g'(x) = 2x + eˣ zero?")
    var gd = 0.0
    var steps = 0
    while (abs(2 * gd + exp(gd)) > 1e-12) { gd -= 0.1 * (2 * gd + exp(gd)); steps++ }   // gradient descent, rate 0.1
    println("   gradient descent: x = ${d(gd)} after $steps steps")
    var nt = 0.0
    steps = 0
    while (abs(2 * nt + exp(nt)) > 1e-12) { nt -= (2 * nt + exp(nt)) / (2 + exp(nt)); steps++ }  // Newton on g'
    println("   Newton on g':     x = ${d(nt)} after $steps steps")
}
