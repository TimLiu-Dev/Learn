import kotlin.math.abs
import kotlin.math.pow

// The forward difference: only one side of x.
fun central(f: (Double) -> Double, x: Double, h: Double): Double = (f(x + h) - f(x)) / h

fun bestStep(f: (Double) -> Double, df: (Double) -> Double, x: Double): Double =
    (1..12).map { 10.0.pow(-it) }.minByOrNull { abs(central(f, x, it) - df(x)) }!!
