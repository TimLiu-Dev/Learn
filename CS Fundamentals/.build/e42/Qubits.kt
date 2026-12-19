import java.util.Locale
import java.util.Random

// A complex number. Amplitudes need them: the phase i is how gates like S rotate a qubit.
class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(k: Double) = C(re * k, im * k)
    fun abs2() = re * re + im * im                       // |z|²: the probability weight
    override fun toString() = f(re) + (if (f(im).startsWith("-")) "-" else "+") + f(im).removePrefix("-") + "i"
}
fun f(x: Double, d: Int = 3): String { val p = Math.pow(10.0, d.toDouble()); return String.format(Locale.ROOT, "%." + d + "f", Math.round(x * p) / p) }

val ZERO = C(0.0, 0.0); val ONE = C(1.0, 0.0); val I = C(0.0, 1.0); val R = C(1 / Math.sqrt(2.0), 0.0)
// A gate is a 2x2 matrix, row by row: g00, g01, g10, g11.
val X = arrayOf(ZERO, ONE, ONE, ZERO)
val H = arrayOf(R, R, R, R * -1.0)
val Z = arrayOf(ONE, ZERO, ZERO, C(-1.0, 0.0))
val S = arrayOf(ONE, ZERO, ZERO, I)

// n qubits = 2^n complex amplitudes. Qubit k is bit k of the index.
class State(val n: Int) {
    val a = Array(1 shl n) { if (it == 0) ONE else ZERO }   // starts in |00…0>
    fun apply(g: Array<C>, k: Int): State {
        val bit = 1 shl k
        for (i in a.indices) if (i and bit == 0) {            // pairs of indices that differ only in bit k
            val x = a[i]; val y = a[i or bit]
            a[i] = g[0] * x + g[1] * y; a[i or bit] = g[2] * x + g[3] * y
        }
        return this
    }
    fun cnot(c: Int, t: Int): State {                         // flip qubit t where qubit c is 1
        for (i in a.indices) if ((i shr c) and 1 == 1 && (i shr t) and 1 == 0) {
            val j = i or (1 shl t); val tmp = a[i]; a[i] = a[j]; a[j] = tmp
        }
        return this
    }
    fun norm() = a.sumOf { it.abs2() }
    fun sample(rnd: Random): Int {                            // one measurement of every qubit (Born rule)
        val r = rnd.nextDouble(); var acc = 0.0
        for (i in a.indices) { acc += a[i].abs2(); if (r < acc) return i }
        return a.size - 1
    }
    fun measure(k: Int, rnd: Random): Int {                   // measure qubit k only; the state collapses
        var p1 = 0.0
        for (i in a.indices) if ((i shr k) and 1 == 1) p1 += a[i].abs2()
        val out = if (rnd.nextDouble() < p1) 1 else 0
        val scale = 1 / Math.sqrt(if (out == 1) p1 else 1 - p1)
        for (i in a.indices) a[i] = if ((i shr k) and 1 == out) a[i] * scale else ZERO
        return out
    }
    fun ket(i: Int) = "|" + Integer.toBinaryString(i).padStart(n, '0') + ">"
    override fun toString() = a.indices.filter { a[it].abs2() > 1e-12 }.joinToString("  ") { ket(it) + " " + a[it] }
}

fun main() {
    println("1. One qubit")
    fun show(name: String, s: State) = println(name.padEnd(8) + s.toString().padEnd(36) + "P(1) = " + f(s.a[1].abs2()))
    show("|0>", State(1)); show("X|0>", State(1).apply(X, 0)); show("H|0>", State(1).apply(H, 0))
    show("HH|0>", State(1).apply(H, 0).apply(H, 0))
    var coin = doubleArrayOf(1.0, 0.0)                         // probabilities of heads, tails
    repeat(2) { coin = doubleArrayOf(0.5 * coin[0] + 0.5 * coin[1], 0.5 * coin[0] + 0.5 * coin[1]) }
    println("a fair coin flip, done twice:".padEnd(44) + "P(1) = " + f(coin[1]))
    show("HZH|0>", State(1).apply(H, 0).apply(Z, 0).apply(H, 0))
    show("SH|0>", State(1).apply(H, 0).apply(S, 0))

    println("2. Measuring H|0> 1000 times (seed 42)")
    val rnd = Random(42); val counts = IntArray(2); val h = State(1).apply(H, 0)
    repeat(1000) { counts[h.sample(rnd)]++ }
    println("0: " + counts[0] + "  1: " + counts[1])

    println("3. A Bell pair: H on qubit 0, then CNOT from qubit 0 to qubit 1")
    val bell = State(2).apply(H, 0).cnot(0, 1)
    println(bell)
    val pairs = IntArray(4); repeat(1000) { pairs[bell.sample(rnd)]++ }
    println("1000 shots: " + (0 until 4).joinToString("  ") { bell.ket(it) + " " + pairs[it] })
    for (trial in 1..3) {
        val b = State(2).apply(H, 0).cnot(0, 1)
        val first = b.measure(0, rnd)
        println("measure qubit 0 -> $first, state is now $b")
    }
    println("norm of the Bell state: " + f(bell.norm(), 12))
}
