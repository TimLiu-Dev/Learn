fun trapezoid(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    val h = (b - a) / n
    var sum = (f(a) + f(b)) / 2
    for (i in 1 until n) sum += f(a + i * h)
    return sum * h
}

// Weights swapped: 2 on the odd points, 4 on the even ones.
fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int): Double {
    require(n > 0 && n % 2 == 0) { "Simpson needs an even number of strips, got $n" }
    val h = (b - a) / n
    var sum = f(a) + f(b)
    for (i in 1 until n) sum += (if (i % 2 == 1) 2 else 4) * f(a + i * h)
    return sum * h / 3
}
