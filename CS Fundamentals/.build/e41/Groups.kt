import java.math.BigInteger
import java.security.MessageDigest
import java.util.Random

// TOY parameters throughout: small enough to break on purpose. Never use them for real.
fun mulmod(a: Long, b: Long, m: Long) = a * b % m                  // safe while m < 2^31
fun powmod(b: Long, e: Long, m: Long): Long {
    var r = 1L; var x = b % m; var k = e
    while (k > 0) { if (k and 1L == 1L) r = mulmod(r, x, m); x = mulmod(x, x, m); k = k shr 1 }
    return r
}

// A safe prime p = 2q + 1; g = 4 is a square, so it generates the subgroup of prime order q.
fun safePrime(bits: Int, rnd: Random): Pair<Long, Long> {
    while (true) {
        val q = BigInteger.probablePrime(bits - 1, rnd)
        val p = q.shiftLeft(1) + BigInteger.ONE
        if (p.isProbablePrime(50)) return p.toLong() to q.toLong()
    }
}

fun bruteLog(g: Long, h: Long, p: Long): Long {                    // try g^0, g^1, g^2, ...
    var v = 1L; var x = 0L
    while (v != h) { v = mulmod(v, g, p); x++ }
    return x
}

var steps = 0L
fun bsgs(g: Long, h: Long, p: Long, q: Long): Long {               // baby step, giant step: ~2*sqrt(q) steps
    val m = Math.ceil(Math.sqrt(q.toDouble())).toLong()
    val table = HashMap<Long, Long>()
    var v = 1L
    for (j in 0 until m) { table.putIfAbsent(v, j); v = mulmod(v, g, p); steps++ }   // baby steps: g^j
    val giant = powmod(powmod(g, m, p), q - 1, p)                  // g^(-m), since g^q = 1
    var y = h
    for (i in 0 until m) {
        steps++
        table[y]?.let { return i * m + it }                         // h * g^(-im) = g^j  =>  x = im + j
        y = mulmod(y, giant, p)
    }
    error("no log")
}

// The curve y^2 = x^3 + 3x + 2 over F_97. null is the point at infinity, O.
const val P = 97L; const val A = 3L; const val B = 2L
data class Pt(val x: Long, val y: Long) { override fun toString() = "($x, $y)" }
fun show(pt: Pt?) = pt?.toString() ?: "O"
fun inv(a: Long) = powmod(Math.floorMod(a, P), P - 2, P)           // Fermat: a^(p-2) = a^-1 mod p
fun add(p1: Pt?, p2: Pt?): Pt? {
    if (p1 == null) return p2
    if (p2 == null) return p1
    if (p1.x == p2.x && Math.floorMod(p1.y + p2.y, P) == 0L) return null   // P + (-P) = O
    val s = if (p1 == p2) Math.floorMod(3 * p1.x * p1.x + A, P) * inv(2 * p1.y) % P   // tangent
            else Math.floorMod(p2.y - p1.y, P) * inv(p2.x - p1.x) % P                 // chord
    val x3 = Math.floorMod(s * s - p1.x - p2.x, P)
    return Pt(x3, Math.floorMod(s * (p1.x - x3) - p1.y, P))
}
fun times(k: Long, pt: Pt?): Pt? {                                  // double-and-add: square-and-multiply again
    var r: Pt? = null; var x = pt; var n = k
    while (n > 0) { if (n and 1L == 1L) r = add(r, x); x = add(x, x); n = n shr 1 }
    return r
}

fun main() {
    val rnd = Random(41)
    val (p, q) = safePrime(31, rnd); val g = 4L
    val a = 1 + (rnd.nextLong() and Long.MAX_VALUE) % (q - 1); val b = 1 + (rnd.nextLong() and Long.MAX_VALUE) % (q - 1)
    val ga = powmod(g, a, p); val gb = powmod(g, b, p)
    println("DH over p = $p: Alice sends $ga, Bob sends $gb, shared ${powmod(gb, a, p)} and ${powmod(ga, b, p)}")

    println("discrete log of Alice's value, group order q = $q (${64 - java.lang.Long.numberOfLeadingZeros(q)} bits):")
    steps = 0; val x = bsgs(g, ga, p, q)
    println("  baby-step giant-step: x = $x in $steps steps; equals Alice's secret: ${x == a}")
    for (bits in listOf(16, 20, 24)) {
        val (pp, qq) = safePrime(bits, rnd)
        val secret = 1 + (rnd.nextLong() and Long.MAX_VALUE) % (qq - 1); val h = powmod(g, secret, pp)
        steps = 0; val viaBsgs = bsgs(g, h, pp, qq)
        println("  %2d-bit group: brute force %,d steps, BSGS %,d steps, same answer: %b".format(
            bits, bruteLog(g, h, pp), steps, viaBsgs == bruteLog(g, h, pp)))
    }

    val points = listOf<Pt?>(null) + (0 until P).flatMap { x0 -> (0 until P).filter { y0 ->
        Math.floorMod(y0 * y0 - (x0 * x0 * x0 + A * x0 + B), P) == 0L }.map { Pt(x0, it) } }
    println("curve y^2 = x^3 + 3x + 2 over F_97 has ${points.size} points (Hasse: within 2*sqrt(97) of 98)")
    fun order(pt: Pt) = (1L..points.size).first { times(it, pt) == null }
    val gen = points[1]!!                                            // 103 is prime: any point but O generates
    println("G = $gen has order ${order(gen)}; 2G = ${show(add(gen, gen))}, G + 2G = ${show(add(gen, add(gen, gen)))}, G + (-G) = ${show(add(gen, Pt(gen.x, P - gen.y)))}")
    val ea = 1 + rnd.nextInt(order(gen).toInt() - 1).toLong(); val eb = 1 + rnd.nextInt(order(gen).toInt() - 1).toLong()
    println("ECDH: a(bG) = ${show(times(ea, times(eb, gen)))}, b(aG) = ${show(times(eb, times(ea, gen)))}")

    val sha = MessageDigest.getInstance("SHA-256")
    for (bits in listOf(16, 20, 24, 28)) {
        val draws = (1..101).map {
            val seen = HashSet<Int>(); var n = 0
            while (true) {
                n++
                val d = sha.digest(java.lang.Long.toString(rnd.nextLong()).toByteArray())
                val t = ((d[0].toInt() and 0xff shl 24) or (d[1].toInt() and 0xff shl 16) or
                         (d[2].toInt() and 0xff shl 8) or (d[3].toInt() and 0xff)) ushr (32 - bits)
                if (!seen.add(t)) break
            }
            n
        }.sorted()
        println("SHA-256 cut to %d bits: median %,d hashes to a collision; sqrt(2 ln2 N) = %,.0f".format(
            bits, draws[50], Math.sqrt(2 * Math.log(2.0) * (1L shl bits))))
    }
}
