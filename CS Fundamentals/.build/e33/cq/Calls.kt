var calls = 0

fun f(n: Int): Int {
    calls++
    if (n <= 1) return 1
    return f(n / 2) + f(n / 2) + f(n / 2)
}

fun main() {
    f(8)
    println(calls)
}
