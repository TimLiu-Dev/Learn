import java.math.BigInteger
import java.math.BigInteger.ONE
import java.math.BigInteger.TWO
import java.math.BigInteger.ZERO
import java.util.Random

// TOY cryptography for learning. Small keys, no padding, home-made primitives. Never use any of it for real.

fun power(b: BigInteger, e: BigInteger, m: BigInteger): BigInteger {
    var r = ONE; var x = b.mod(m)
    for (i in 0 until e.bitLength()) { if (e.testBit(i)) r = r * x % m; x = x * x % m }
    return r
}

fun egcd(a: BigInteger, b: BigInteger): Triple<BigInteger, BigInteger, BigInteger> {
    if (b.signum() == 0) return Triple(a, ONE, ZERO)
    val (g, x, y) = egcd(b, a.mod(b))
    return Triple(g, y, x - a.divide(b) * y)
}

fun inverse(a: BigInteger, m: BigInteger): BigInteger {
    val (g, x, _) = egcd(a, m)
    require(g == ONE) { "no inverse" }
    return x.mod(m)
}

fun witness(n: BigInteger, a: BigInteger): Boolean {                  // true: a proves n composite
    val s = (n - ONE).lowestSetBit
    var y = power(a, (n - ONE).shiftRight(s), n)
    if (y == ONE || y == n - ONE) return false
    repeat(s - 1) { y = y * y % n; if (y == n - ONE) return false }
    return true
}

fun probablyPrime(n: BigInteger, rnd: Random, rounds: Int = 20): Boolean {
    if (n < BigInteger.valueOf(4)) return n == TWO || n == BigInteger.valueOf(3)
    if (!n.testBit(0)) return false
    repeat(rounds) {
        var a: BigInteger
        do a = BigInteger(n.bitLength(), rnd) while (a < TWO || a > n - TWO)
        if (witness(n, a)) return false
    }
    return true
}

fun randomPrime(bits: Int, rnd: Random): BigInteger {
    while (true) {
        val c = BigInteger(bits, rnd).setBit(bits - 1).setBit(0)          // top bit set: really `bits` long
        if (probablyPrime(c, rnd)) return c
    }
}

class Rsa(val n: BigInteger, val e: BigInteger, private val d: BigInteger) {
    fun encrypt(m: BigInteger) = power(m, e, n)
    fun decrypt(c: BigInteger) = power(c, d, n)
    companion object {
        val E: BigInteger = BigInteger.valueOf(65537)
        fun fromPrimes(p: BigInteger, q: BigInteger) = Rsa(p * q, E, inverse(E, (p - ONE) * (q - ONE)))
    }
}

fun primeFor(rnd: Random): BigInteger {                                // a 64-bit prime with gcd(e, p-1) = 1
    while (true) { val p = randomPrime(64, rnd); if ((p - ONE).gcd(Rsa.E) == ONE) return p }
}

fun bsgs(g: BigInteger, h: BigInteger, p: BigInteger, q: BigInteger): Pair<BigInteger, Int> {
    val m = q.sqrt() + ONE
    val table = HashMap<BigInteger, BigInteger>()
    var v = ONE; var j = ZERO; var steps = 0
    while (j < m) { table.putIfAbsent(v, j); v = v * g % p; j += ONE; steps++ }
    val giant = power(power(g, m, p), q - ONE, p)                      // g^(-m)
    var y = h; var i = ZERO
    while (i < m) {
        steps++
        table[y]?.let { return (i * m + it) to steps }
        y = y * giant % p; i += ONE
    }
    error("no log")
}

fun main() {
    val rnd = Random(41)

    // 1. Toy RSA from your own parts, checked against the JDK.
    val key = Rsa.fromPrimes(primeFor(rnd), primeFor(rnd))
    val ok = (1..1000).all { val m = BigInteger(100, rnd); key.decrypt(key.encrypt(m)) == m }
    val agree = (1..1000).all { val n = BigInteger(40, rnd); probablyPrime(n, rnd) == n.isProbablePrime(50) }
    println("toy RSA: ${key.n.bitLength()}-bit n, 1000 round trips ok: $ok; my Miller-Rabin agrees with the JDK on 1000 numbers: $agree")

    // 2. Toy Diffie-Hellman in a 40-bit safe-prime group.
    var q: BigInteger; var p: BigInteger
    do { q = randomPrime(39, rnd); p = q.shiftLeft(1) + ONE } while (!probablyPrime(p, rnd))
    val g = BigInteger.valueOf(4)
    val a = BigInteger(38, rnd) + ONE; val b = BigInteger(38, rnd) + ONE
    val ga = power(g, a, p); val gb = power(g, b, p)
    println("toy DH: p = $p, shared secrets agree: ${power(gb, a, p) == power(ga, b, p)}")

    // 3. Attack: twelve devices made keys with a starved random generator. The first prime
    //    came from a generator seeded with one of only 16 values; the second was fine.
    val keys = (0 until 12).map { Rsa.fromPrimes(primeFor(Random(rnd.nextInt(16).toLong())), primeFor(rnd)) }
    val sent = keys.indices.map { keys[it].encrypt(BigInteger(1, "hello device $it".toByteArray())) }
    val broken = sortedMapOf<Int, Rsa>()
    for (i in keys.indices) for (j in i + 1 until keys.size) {
        val f = keys[i].n.gcd(keys[j].n)
        if (f != ONE && f != keys[i].n) for (k in listOf(i, j)) broken[k] = Rsa.fromPrimes(f, keys[k].n / f)
    }
    println("attack 1, gcd of every pair of 12 public moduli: factored keys ${broken.keys}")
    val read = broken.map { (k, priv) -> String(priv.decrypt(sent[k]).toByteArray()) }
    println("  decrypted ${read.size} intercepted messages: ${read.joinToString(" | ")}")

    // 4. Attack: the DH group is far too small. Baby-step giant-step finds Alice's secret.
    val (found, steps) = bsgs(g, ga, p, q)
    println("attack 2, discrete log in the 40-bit group: a found in %,d steps (q is about %,.0f); eavesdropper's key matches: %b"
        .format(steps, q.toDouble(), power(gb, found, p) == power(gb, a, p)))
}
