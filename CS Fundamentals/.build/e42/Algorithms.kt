import java.util.Locale
import kotlin.math.*

class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(k: Double) = C(re * k, im * k)
    fun abs2() = re * re + im * im
}
val R = C(1 / sqrt(2.0), 0.0)
val H = arrayOf(R, R, R, R * -1.0)

class State(val n: Int) {
    val a = Array(1 shl n) { if (it == 0) C(1.0, 0.0) else C(0.0, 0.0) }
    fun apply(g: Array<C>, k: Int) {
        val bit = 1 shl k
        for (i in a.indices) if (i and bit == 0) {
            val x = a[i]; val y = a[i or bit]
            a[i] = g[0] * x + g[1] * y; a[i or bit] = g[2] * x + g[3] * y
        }
    }
    fun hAll() { for (k in 0 until n) apply(H, k) }
    // A phase oracle: one query to f flips the sign of every basis state x with f(x) = 1.
    fun oracle(f: (Int) -> Boolean) { for (x in a.indices) if (f(x)) a[x] = a[x] * -1.0 }
    fun diffuse() { hAll(); for (x in 1 until a.size) a[x] = a[x] * -1.0; hAll() }   // 2|s><s| - I
}

fun p(x: Double, d: Int = 4) = String.format(Locale.ROOT, "%." + d + "f", Math.round(x * 10.0.pow(d)) / 10.0.pow(d))

fun main() {
    println("1. Deutsch-Jozsa, n = 4: is f constant or balanced? One query.")
    val fs = linkedMapOf<String, (Int) -> Boolean>(
        "constant 0" to { _ -> false }, "constant 1" to { _ -> true },
        "lowest bit" to { x -> x and 1 == 1 }, "top bit" to { x -> x >= 8 },
        "parity" to { x -> Integer.bitCount(x) % 2 == 1 })
    for ((name, f) in fs) {
        val s = State(4); s.hAll(); s.oracle(f); s.hAll()
        val table = (0 until 16).joinToString("") { if (f(it)) "1" else "0" }
        println(name.padEnd(11) + " f = " + table + "  P(|0000>) = " + p(s.a[0].abs2()) + "  -> " + if (s.a[0].abs2() > 0.5) "constant" else "balanced")
    }
    println("a deterministic classical check needs up to 2^3 + 1 = 9 queries")

    println("2. Grover, n = 4 (N = 16), marked item 11: probability of measuring it")
    val theta = asin(1 / sqrt(16.0))
    val s = State(4); s.hAll()
    for (k in 0..6) {
        println("after $k iterations: " + p(s.a[11].abs2()) + "   formula sin^2((2k+1)theta) = " + p(sin((2 * k + 1) * theta).pow(2)))
        s.oracle { it == 11 }                                       // mark: flip the sign of |1011>
        s.diffuse()
    }

    println("3. Queries to find 1 marked item among N")
    println("   n       N  Grover  P(success)  classical average (N+1)/2")
    for (n in 2..12 step 2) {
        val big = 1 shl n; val k = floor(PI / 4 * sqrt(big.toDouble())).toInt(); val m = big / 3
        val g = State(n); g.hAll()
        repeat(k) { g.oracle { it == m }; g.diffuse() }
        println(String.format(Locale.ROOT, "%4d %7d %7d  %10s  %10.1f", n, big, k, p(g.a[m].abs2()), (big + 1) / 2.0))
    }
}
