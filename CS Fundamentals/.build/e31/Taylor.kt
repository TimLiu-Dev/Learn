import java.util.Locale
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

// 1 + x + x²/2! + … + xⁿ/n!, each term built from the last one.
fun expTaylor(x: Double, degree: Int): Double {
    var term = 1.0
    var sum = 1.0
    for (k in 1..degree) { term *= x / k; sum += term }
    return sum
}

// x − x³/3! + x⁵/5! − …, terms up to x^(2·terms−1).
fun sinTaylor(x: Double, terms: Int): Double {
    var term = x
    var sum = x
    for (k in 1 until terms) { term *= -x * x / ((2 * k) * (2 * k + 1)); sum += term }
    return sum
}

// Shift x by a whole number of turns (2π) so it lands in [−π, π], where the series is short and safe.
fun sinReduced(x: Double, terms: Int) = sinTaylor(x - 2 * PI * Math.rint(x / (2 * PI)), terms)

fun e(x: Double) = String.format(Locale.ROOT, "%.1e", x)
fun g(x: Double) = String.format(Locale.ROOT, "%.6e", x)

fun main() {
    println("1. eˣ at x = 1 from its Taylor polynomial: actual error vs the remainder bound e/(n+1)!")
    var fact = 1.0
    for (n in 1..16) {
        fact *= (n + 1)                                       // (n+1)!
        if (n % 3 == 1) println("   degree ${String.format(Locale.ROOT, "%2d", n)}   error ${e(abs(expTaylor(1.0, n) - E))}   bound ${e(E / fact)}")
    }
    println("2. sin x from 100 terms of its series, straight vs range-reduced")
    for (x in listOf(1.0, 10.0, 40.0)) {
        println("   x = ${String.format(Locale.ROOT, "%4.1f", x)}   Math.sin ${g(sin(x))}   straight ${g(sinTaylor(x, 100))}   reduced ${g(sinReduced(x, 100))}")
    }
    println("3. e^-20 = ${g(exp(-20.0))}   straight series ${g(expTaylor(-20.0, 100))}   1 / series(20) ${g(1 / expTaylor(20.0, 100))}")
}
