import java.util.Locale
import kotlin.math.sqrt

// A 64-bit mixer (the finaliser of SplitMix64): turns String.hashCode plus a seed into a well-spread hash.
fun mix(x: Long): Long {
    var z = x
    z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
    z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
    return z xor (z ushr 31)
}

fun bucket(key: String, seed: Long, n: Int) = Math.floorMod(mix(key.hashCode() + seed * 0x9E3779B97F4A7C15uL.toLong()), n)

class Trial(val longest: Int, val missCost: Double)

// Insert n keys into n chained buckets, with one hash function or with two (join the shorter chain).
fun trial(n: Int, twoChoices: Boolean, seed: Long): Trial {
    val chain = IntArray(n)
    for (i in 0 until n) {
        val key = "key$i"
        val a = bucket(key, 2 * seed, n)
        val b = if (twoChoices) bucket(key, 2 * seed + 1, n) else a
        chain[if (chain[b] < chain[a]) b else a]++
    }
    // an unsuccessful lookup reads every entry in the chains it must search: one chain, or two
    var cost = 0.0
    for (i in 0 until n) {
        val key = "absent$i"
        cost += chain[bucket(key, 2 * seed, n)] + if (twoChoices) chain[bucket(key, 2 * seed + 1, n)] else 0
    }
    return Trial(chain.max(), cost / n)
}

fun ci(xs: DoubleArray): String {
    val m = xs.average(); val s = sqrt(xs.sumOf { (it - m) * (it - m) } / (xs.size - 1))
    val half = 1.96 * s / sqrt(xs.size.toDouble())
    return String.format(Locale.ROOT, "%.2f [%.2f, %.2f]", m, m - half, m + half)
}

fun main() {
    val n = 1_000_000; val runs = 20
    println("CLAIM   Two hash functions + insert into the shorter chain: longest chain about ln ln n / ln 2 + O(1),")
    println("        against about ln n / ln ln n for one hash function (Azar, Broder, Karlin and Upfal; survey by Mitzenmacher et al.).")
    println("SETUP   n = 1,000,000 keys \"key0\".. into 1,000,000 buckets; String.hashCode mixed with SplitMix64; $runs seeds per row.")
    for (two in listOf(false, true)) {
        val t = Array(runs) { trial(n, two, it.toLong()) }
        println(String.format(Locale.ROOT, "RESULT  %-12s longest chain %s, range %d..%d; entries read per miss %s",
            if (two) "two hashes" else "one hash", ci(DoubleArray(runs) { t[it].longest.toDouble() }),
            t.minOf { it.longest }, t.maxOf { it.longest }, ci(DoubleArray(runs) { t[it].missCost })))
    }
}
