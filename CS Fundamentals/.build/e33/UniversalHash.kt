import java.util.Random

const val P = 1031                                          // a prime, and the table size

// The dot-product family (MIT 6.046 L8): key digits k_i, random a_i in [0, P), h(k) = sum a_i k_i mod P.
// Here the digits are the chars, which are all below P.
class DotHash(len: Int, rnd: Random) {
    private val a = IntArray(len) { rnd.nextInt(P) }
    fun hash(s: String): Int {
        var h = 0L
        for (i in s.indices) h = (h + a[i].toLong() * s[i].code) % P
        return h.toInt()
    }
}

fun report(name: String, keys: List<String>, h: (String) -> Int) {
    val buckets = IntArray(P)
    for (k in keys) buckets[h(k)]++
    val pairs = buckets.sumOf { it.toLong() * (it - 1) / 2 }
    println("  %-24s %4d slots used, longest chain %4d, colliding pairs %6d".format(name, buckets.count { it > 0 }, buckets.max(), pairs))
}

fun main() {
    // L19's flood: every string glued from "Aa" and "BB" has the same String.hashCode.
    val keys = (0 until 1024).map { m -> (0 until 10).joinToString("") { if (m shr it and 1 == 1) "BB" else "Aa" } }
    println("${keys.size} keys like ${keys[1]}, table of $P slots")
    report("String.hashCode mod P", keys) { Math.floorMod(it.hashCode(), P) }
    val rnd = Random(34)
    for (seed in 1..3) {
        val h = DotHash(20, rnd)
        report("dot-product, draw $seed", keys) { h.hash(it) }
    }
    println("  universal bound on colliding pairs: C(1024, 2) / $P = %.1f".format(1024.0 * 1023 / 2 / P))
    val (x, y) = keys[0] to keys[1023]
    val tries = 100_000
    val hits = (1..tries).count { val h = DotHash(20, rnd); h.hash(x) == h.hash(y) }
    println("one fixed pair, $tries random draws: collided $hits times; 1/P predicts %.1f".format(tries.toDouble() / P))
}
