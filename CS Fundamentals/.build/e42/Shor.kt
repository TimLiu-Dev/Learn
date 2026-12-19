import java.util.Locale
import java.util.Random
import kotlin.math.*

class C(val re: Double, val im: Double) {
    operator fun plus(o: C) = C(re + o.re, im + o.im)
    operator fun times(o: C) = C(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(k: Double) = C(re * k, im * k)
    fun abs2() = re * re + im * im
}
fun f(x: Double, d: Int = 4) = String.format(Locale.ROOT, "%." + d + "f", Math.round(x * 10.0.pow(d)) / 10.0.pow(d))
fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
fun powMod(a: Int, e: Int, n: Int): Int { var r = 1; repeat(e) { r = r * a % n }; return r }

// The denominator of the last continued-fraction convergent of y/q that is below limit.
fun denominator(y: Int, q: Int, limit: Int): Int {
    var num = y; var den = q; var h0 = 1; var h1 = 0                 // h: convergent denominators
    var best = 1
    while (den != 0) {
        val t = num / den
        val h2 = t * h1 + h0
        if (h2 >= limit) break
        best = h2; h0 = h1; h1 = h2
        val rem = num - t * den; num = den; den = rem
    }
    return best
}

fun compare(coded: Double, bare: Double) = if (coded < bare) "better" else if (coded == bare) "same" else "worse"

fun main() {
    val n = 15; val a = 7
    println("1. The classical half: factor $n using the period of $a^x mod $n")
    println("x:".padEnd(12) + (0..8).joinToString(" ") { "%2d".format(it) })
    println("$a^x mod $n: " + (0..8).joinToString(" ") { "%2d".format(powMod(a, it, n)) })
    println("period r = 4: $a^(r/2) = 49 squares to 1 (mod $n) but isn't +-1, so gcd(48, $n) = " + gcd(48, n) + " and gcd(50, $n) = " + gcd(50, n))

    println("2. The quantum half, simulated: 8 input qubits (Q = 256) + 4 output qubits")
    val q = 256
    val amp = Array(q * 16) { C(0.0, 0.0) }                            // index = x * 16 + (a^x mod n)
    for (x in 0 until q) amp[x * 16 + powMod(a, x, n)] = C(1 / 16.0, 0.0) // H on the input, then compute f(x)
    val rnd = Random(2042)
    val pOut = DoubleArray(16); for (i in amp.indices) pOut[i % 16] += amp[i].abs2()
    var r = rnd.nextDouble(); var v = 0
    while (r >= pOut[v]) { r -= pOut[v]; v++ }                          // measure the output register
    println("measured output register: $v, leaving x = " + (0 until q).filter { powMod(a, it, n) == v }.take(4).joinToString(", ") + ", ... (every 4th x)")
    val input = Array(q) { x -> amp[x * 16 + v] * (1 / sqrt(pOut[v])) } // the collapsed input register
    val out = DoubleArray(q)                                            // the QFT, done directly as a DFT
    for (y in 0 until q) {
        var s = C(0.0, 0.0)
        for (x in 0 until q) { val ang = 2 * PI * x * y / q; s = s + input[x] * C(cos(ang), sin(ang)) }
        out[y] = (s * (1 / sqrt(q.toDouble()))).abs2()
    }
    println("after the QFT, nonzero probabilities: " + (0 until q).filter { out[it] > 1e-9 }.joinToString("  ") { "y=$it: " + f(out[it]) })
    for (shot in 1..5) {
        var t = rnd.nextDouble(); var y = 0
        while (t >= out[y]) { t -= out[y]; y++ }
        val rr = denominator(y, q, n)
        val ok = powMod(a, rr, n) == 1 && rr % 2 == 0
        println("shot $shot: y = $y, y/Q = " + f(y / q.toDouble()) + " -> r = $rr " +
            if (ok) "-> factors " + gcd(powMod(a, rr / 2, n) - 1, n) + " x " + gcd(powMod(a, rr / 2, n) + 1, n) else "-> no luck, run again")
    }

    println("3. A 3-qubit repetition code fixes one bit flip without looking at the data")
    val st = Array(8) { C(0.0, 0.0) }; st[0] = C(0.6, 0.0); st[1] = C(0.8, 0.0)   // 0.6|0> + 0.8|1> on qubit 0
    fun cnot(c: Int, t: Int) { for (i in 0 until 8) if ((i shr c) and 1 == 1 && (i shr t) and 1 == 0) { val j = i or (1 shl t); val tmp = st[i]; st[i] = st[j]; st[j] = tmp } }
    fun x(k: Int) { for (i in 0 until 8) if ((i shr k) and 1 == 0) { val j = i or (1 shl k); val tmp = st[i]; st[i] = st[j]; st[j] = tmp } }
    fun show() = (0 until 8).filter { st[it].abs2() > 1e-12 }.joinToString("  ") { "|" + Integer.toBinaryString(it).padStart(3, '0') + "> " + f(st[it].re, 1) }
    cnot(0, 1); cnot(0, 2); println("encoded:         " + show())
    x(1); println("noise flips q1:  " + show())
    val i0 = (0 until 8).first { st[it].abs2() > 1e-12 }                   // every term has the same parities
    val s1 = (i0 and 1) xor ((i0 shr 1) and 1); val s2 = ((i0 shr 1) and 1) xor ((i0 shr 2) and 1)
    val bad = if (s1 == 1 && s2 == 1) 1 else if (s1 == 1) 0 else if (s2 == 1) 2 else -1
    println("syndrome q0^q1 = $s1, q1^q2 = $s2 -> flip qubit $bad")
    if (bad >= 0) x(bad)
    cnot(0, 2); cnot(0, 1); println("decoded:         " + show())

    println("4. Logical error rate of the repetition code vs one bare qubit (100000 trials each)")
    for (p in doubleArrayOf(0.01, 0.05, 0.1, 0.3, 0.5, 0.6)) {
        var fails = 0
        repeat(100000) { var flips = 0; repeat(3) { if (rnd.nextDouble() < p) flips++ }; if (flips >= 2) fails++ }
        println("p = " + f(p, 2) + ": coded " + f(fails / 100000.0) + "  formula 3p^2 - 2p^3 = " + f(3 * p * p - 2 * p * p * p) + "  " + compare(3 * p * p - 2 * p * p * p, p))
    }
}
