fun trapezoid(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    TODO("h * (f(a)/2 + f(a+h) + ... + f(b-h) + f(b)/2)")
}

fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    TODO("h/3 * (f(a) + 4f(a+h) + 2f(a+2h) + ... + 4f(b-h) + f(b)); n must be even")
}
