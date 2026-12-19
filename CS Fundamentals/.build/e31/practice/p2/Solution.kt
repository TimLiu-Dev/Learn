fun trapezoid(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    val h = (b - a) / n
    var sum = (f(a) + f(b)) / 2                               // the two ends count half
    for (i in 1 until n) sum += f(a + i * h)
    return sum * h
}

fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    require(n > 0 && n % 2 == 0) { "Simpson needs an even number of strips, got $n" }
    val h = (b - a) / n
    var sum = f(a) + f(b)
    for (i in 1 until n) sum += (if (i % 2 == 1) 4 else 2) * f(a + i * h)   // odd points 4, even points 2
    return sum * h / 3
}
