import java.math.BigInteger
import java.math.BigInteger.ONE
import java.math.BigInteger.TWO
import java.math.BigInteger.ZERO

fun big(n: Long): BigInteger = BigInteger.valueOf(n)

// Extended Euclid: (g, x, y) with a*x + b*y = g = gcd(a, b).
fun egcd(a: BigInteger, b: BigInteger): Triple<BigInteger, BigInteger, BigInteger> {
    if (b.signum() == 0) return Triple(a, ONE, ZERO)
    val (g, x, y) = egcd(b, a.mod(b))
    return Triple(g, y, x - a.divide(b) * y)
}

fun inverse(a: BigInteger, m: BigInteger): BigInteger {
    val (g, x, _) = egcd(a, m)
    require(g == ONE) { "$a has no inverse mod $m" }
    return x.mod(m)                                       // x may be negative: bring it into 0..m-1
}

var mults = 0L
// Square-and-multiply: one squaring per bit of e, one extra multiply per 1 bit.
fun power(b: BigInteger, e: BigInteger, m: BigInteger): BigInteger {
    var result = ONE; var base = b.mod(m)
    for (i in 0 until e.bitLength()) {
        if (e.testBit(i)) { result = result * base % m; mults++ }
        base = base * base % m; mults++
    }
    return result
}

fun fermat(n: BigInteger, a: BigInteger) = power(a, n - ONE, n) == ONE

// One Miller-Rabin round: n - 1 = 2^s * r with r odd. true = "n may be prime", false = "n is composite".
fun millerRabin(n: BigInteger, a: BigInteger): Boolean {
    val r = (n - ONE).shiftRight((n - ONE).lowestSetBit); val s = (n - ONE).lowestSetBit
    var y = power(a, r, n)
    if (y == ONE || y == n - ONE) return true
    repeat(s - 1) {
        y = y * y % n
        if (y == n - ONE) return true
    }
    return false                                          // a is a witness: n is certainly composite
}

fun isProbablePrime(n: BigInteger, rounds: Int, rnd: java.util.Random): Boolean {
    if (n < big(4)) return n == TWO || n == big(3)
    if (!n.testBit(0)) return false
    repeat(rounds) {
        var a: BigInteger
        do a = BigInteger(n.bitLength(), rnd) while (a < TWO || a > n - TWO)
        if (!millerRabin(n, a)) return false
    }
    return true
}

fun main() {
    val (g, x, y) = egcd(big(240), big(46))
    println("egcd(240, 46) = $g = 240*($x) + 46*($y)")
    println("inverse of 17 mod 3120 = ${inverse(big(17), big(3120))}, and 17*2753 mod 3120 = ${big(17 * 2753).mod(big(3120))}")
    try { inverse(big(6), big(9)) } catch (e: IllegalArgumentException) { println("inverse(6, 9): ${e.message}") }

    val e = TWO.pow(64) - ONE; val m = big(1_000_000_007)
    mults = 0
    val p = power(big(3), e, m)
    println("3^(2^64-1) mod 1e9+7 = $p in $mults multiplications; BigInteger.modPow agrees: ${p == big(3).modPow(e, m)}")

    val carmichael = big(561)                             // 3 * 11 * 17
    val coprime = (2L..560L).map(::big).filter { it.gcd(carmichael) == ONE }
    println("561: Fermat fooled by ${coprime.count { fermat(carmichael, it) }} of ${coprime.size} coprime bases; " +
            "Miller-Rabin fooled by ${coprime.count { millerRabin(carmichael, it) }}")
    val liars = (1L..90L).map(::big).filter { millerRabin(big(91), it) }
    println("strong liars for 91: ${liars.size} -> $liars")

    var worst = 0.0; var worstN = 0L
    for (n in 15L..3001L step 2) {
        val bn = big(n)
        if (bn.isProbablePrime(50)) continue
        val ratio = (1L until n).count { millerRabin(bn, big(it)) }.toDouble() / (n - 1)
        if (ratio > worst) { worst = ratio; worstN = n }
    }
    println("odd composites 15..3001: worst liar fraction %.4f (n = %d), bound 0.25".format(worst, worstN))

    val rnd = java.util.Random(41)
    val mine = (2L..100_000L).count { isProbablePrime(big(it), 10, rnd) }
    val jdk = (2L..100_000L).count { big(it).isProbablePrime(50) }
    println("primes below 100,000: mine $mine, BigInteger.isProbablePrime $jdk")
}
