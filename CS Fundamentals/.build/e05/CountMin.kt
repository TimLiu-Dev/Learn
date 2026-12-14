import java.util.Random
import kotlin.math.E
import kotlin.math.ceil
import kotlin.math.ln

// Count-min sketch: d rows of w counters. add bumps one counter per row; estimate takes the smallest.
class CountMin(epsilon: Double, delta: Double) {
    val w = ceil(E / epsilon).toInt()                       // width: error at most epsilon * n...
    val d = ceil(ln(1 / delta)).toInt()                     // depth: ...except with probability delta
    private val table = Array(d) { IntArray(w) }

    private fun column(row: Int, h: Long): Int {            // h1 + row * h2, as L56's Bloom filter
        val h1 = h.toInt(); val h2 = (h ushr 32).toInt()
        return Math.floorMod(h1 + row * h2, w)
    }

    fun add(key: String) { val h = hash64(key); for (r in 0 until d) table[r][column(r, h)]++ }

    fun estimate(key: String): Int { val h = hash64(key); return (0 until d).minOf { r -> table[r][column(r, h)] } }
}

fun hash64(s: String): Long {                               // FNV-1a, then MurmurHash3's fmix64 (L56)
    var h = 0xcbf29ce484222325uL.toLong()
    for (b in s.toByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
    h = h xor (h ushr 33); h *= 0xff51afd7ed558ccduL.toLong()
    h = h xor (h ushr 33); h *= 0xc4ceb9fe1a85ec53uL.toLong()
    return h xor (h ushr 33)
}

// A Zipf-like stream: page r (1-based) is viewed with probability proportional to 1/r.
fun zipfStream(n: Int, pages: Int, rnd: Random): List<String> {
    val cdf = DoubleArray(pages)
    var sum = 0.0
    for (r in 1..pages) { sum += 1.0 / r; cdf[r - 1] = sum }
    return List(n) {
        val i = java.util.Arrays.binarySearch(cdf, rnd.nextDouble() * sum)
        "/page/" + ((if (i >= 0) i else -i - 1) + 1)
    }
}

fun main() {
    val n = 1_000_000
    val stream = zipfStream(n, 50_000, Random(5))
    val cm = CountMin(epsilon = 0.001, delta = 0.01)
    val exact = HashMap<String, Int>()
    for (page in stream) { cm.add(page); exact.merge(page, 1, Int::plus) }

    println("sketch: ${cm.d} rows x ${cm.w} counters = ${cm.d * cm.w * 4 / 1024} KB; exact map: ${exact.size} keys")
    for ((page, count) in exact.entries.sortedByDescending { it.value }.take(5))
        println("%-12s exact %6d  estimate %6d".format(page, count, cm.estimate(page)))
    val over = exact.map { (page, count) -> cm.estimate(page) - count }
    val bound = 0.001 * n
    println("never under: ${over.all { it >= 0 }}, largest over: ${over.max()}, bound epsilon*n = ${bound.toInt()}")
    println("keys over the bound: ${over.count { it > bound }} of ${over.size} (delta allows 1%)")
}
