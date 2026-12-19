data class Root(val x: Double, val steps: Int)

fun newton(f: (Double) -> Double, df: (Double) -> Double, x0: Double, maxSteps: Int = 50): Root {
    TODO("x -= f(x) / df(x) until the step is under 1e-12; guard against df = 0 and too many steps")
}
