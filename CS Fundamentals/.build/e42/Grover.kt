import java.util.Locale
import java.util.Random
import kotlin.math.*

class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(k: Double) = C(re * k, im * k)
    fun abs2() = re * re + im * im
}
val ZERO = C(0.0, 0.0); val ONE = C(1.0, 0.0); val R = C(1 / sqrt(2.0), 0.0)
val H = arrayOf(R, R, R, R * -1.0); val X = arrayOf(ZERO, ONE, ONE, ZERO)
fun f(x: Double, d: Int = 4) = String.format(Locale.ROOT, "%." + d + "f", Math.round(x * 10.0.pow(d)) / 10.0.pow(d))

// A state-vector simulator that only knows gates. Every gate checks that the norm stays 1.
class QSim(val n: Int) {
    var a = Array(1 shl n) { if (it == 0) ONE else ZERO }
    var gates = 0; var worstNorm = 0.0
    private fun done() { gates++; worstNorm = max(worstNorm, abs(a.sumOf { it.abs2() } - 1)) }
    fun gate(g: Array<C>, k: Int) {
        val bit = 1 shl k
        for (i in a.indices) if (i and bit == 0) {
            val x = a[i]; val y = a[i or bit]
            a[i] = g[0] * x + g[1] * y; a[i or bit] = g[2] * x + g[3] * y
        }
        done()
    }
    fun mcz() { a[a.size - 1] = a[a.size - 1] * -1.0; done() }   // Z controlled by all other qubits: flips |11…1>
    fun sample(rnd: Random): Int {
        val r = rnd.nextDouble(); var acc = 0.0
        for (i in a.indices) { acc += a[i].abs2(); if (r < acc) return i }
        return a.size - 1
    }
}

fun grover(n: Int, marked: Int, k: Int): QSim {
    val q = QSim(n)
    for (j in 0 until n) q.gate(H, j)
    repeat(k) {
        // oracle: X on the qubits where marked has a 0 turns |marked> into |11…1>, MCZ flips it, X undoes
        for (j in 0 until n) if ((marked shr j) and 1 == 0) q.gate(X, j)
        q.mcz()
        for (j in 0 until n) if ((marked shr j) and 1 == 0) q.gate(X, j)
        // diffusion: H, X, MCZ, X, H on every qubit = -(2|s><s| - I)
        for (j in 0 until n) q.gate(H, j); for (j in 0 until n) q.gate(X, j)
        q.mcz()
        for (j in 0 until n) q.gate(X, j); for (j in 0 until n) q.gate(H, j)
    }
    return q
}

// The same algorithm written with amplitudes directly (Part 2), to check the gate version against.
fun direct(n: Int, marked: Int, k: Int): DoubleArray {
    val size = 1 shl n
    val amp = DoubleArray(size) { 1 / sqrt(size.toDouble()) }
    repeat(k) {
        amp[marked] = -amp[marked]
        val mean = amp.average()
        for (i in amp.indices) amp[i] = 2 * mean - amp[i]               // inversion about the mean
    }
    return DoubleArray(size) { amp[it] * amp[it] }
}

fun main() {
    val rnd = Random(2042)
    for ((n, marked) in listOf(3 to 5, 4 to 11)) {
        val size = 1 shl n; val k = floor(PI / 4 * sqrt(size.toDouble())).toInt()
        val q = grover(n, marked, k)
        val check = direct(n, marked, k)
        val diff = (0 until size).maxOf { abs(q.a[it].abs2() - check[it]) }
        val label = Integer.toBinaryString(marked).padStart(n, '0')
        println("n = $n (N = $size), marked |$label>, $k iterations, ${q.gates} gates")
        println("  P(marked) = " + f(q.a[marked].abs2()) + ", theory sin^2((2k+1)theta) = " + f(sin((2 * k + 1) * asin(1 / sqrt(size.toDouble()))).pow(2)))
        println("  worst norm drift " + String.format(Locale.ROOT, "%.1e", q.worstNorm) + ", max difference from the direct version " + String.format(Locale.ROOT, "%.1e", diff))
        val counts = IntArray(size); repeat(1000) { counts[q.sample(rnd)]++ }
        val top = counts.indices.sortedByDescending { counts[it] }.take(3)
        println("  1000 shots: " + top.joinToString("  ") { "|" + Integer.toBinaryString(it).padStart(n, '0') + "> " + counts[it] } + "  (others " + (1000 - top.sumOf { counts[it] }) + ")")
    }
}
