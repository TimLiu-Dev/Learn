import kotlin.math.abs

data class Root(val x: Double, val steps: Int)

// No check for a flat tangent: dividing by 0.0 gives Infinity, then NaN.
fun newton(f: (Double) -> Double, df: (Double) -> Double, x0: Double, maxSteps: Int = 50): Root {
    var x = x0
    for (step in 1..maxSteps) {
        val dx = f(x) / df(x)
        x -= dx
        if (abs(dx) < 1e-12) return Root(x, step)
    }
    throw IllegalStateException("no convergence after $maxSteps steps, last x = $x")
}
