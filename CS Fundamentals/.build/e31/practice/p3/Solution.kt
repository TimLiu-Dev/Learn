import kotlin.math.abs

data class Root(val x: Double, val steps: Int)

fun newton(f: (Double) -> Double, df: (Double) -> Double, x0: Double, maxSteps: Int = 50): Root {
    var x = x0
    for (step in 1..maxSteps) {
        val slope = df(x)
        if (slope == 0.0) throw ArithmeticException("flat tangent at x = $x")
        val dx = f(x) / slope
        x -= dx
        if (abs(dx) < 1e-12) return Root(x, step)
    }
    throw IllegalStateException("no convergence after $maxSteps steps, last x = $x")
}
