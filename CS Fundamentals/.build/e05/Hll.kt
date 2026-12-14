import kotlin.math.ln
import kotlin.math.pow

// HyperLogLog (Flajolet et al. 2007): m = 2^b registers, each the longest run of leading zeros seen + 1.
class Hll(val b: Int) {
    val m = 1 shl b
    private val reg = ByteArray(m)

    fun add(key: String) {
        val h = hash64(key)
        val j = (h ushr (64 - b)).toInt()                   // the first b bits pick a register
        val rest = h shl b                                  // the other 64 - b bits
        val rho = minOf(java.lang.Long.numberOfLeadingZeros(rest) + 1, 64 - b + 1)   // position of the first 1
        if (rho > reg[j]) reg[j] = rho.toByte()
    }

    fun estimate(): Double {
        val alpha = when (m) { 16 -> 0.673; 32 -> 0.697; 64 -> 0.709; else -> 0.7213 / (1 + 1.079 / m) }
        val raw = alpha * m * m / reg.sumOf { 2.0.pow(-it.toInt()) }   // a harmonic mean, scaled
        val zeros = reg.count { it.toInt() == 0 }
        return if (raw <= 2.5 * m && zeros > 0) m * ln(m.toDouble() / zeros) else raw   // small-range correction
    }
}

fun hash64(s: String): Long {                               // FNV-1a, then MurmurHash3's fmix64 (L56)
    var h = 0xcbf29ce484222325uL.toLong()
    for (b in s.toByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
    h = h xor (h ushr 33); h *= 0xff51afd7ed558ccduL.toLong()
    h = h xor (h ushr 33); h *= 0xc4ceb9fe1a85ec53uL.toLong()
    return h xor (h ushr 33)
}

fun main() {
    println("distinct     b=10 (1 KB) error    b=14 (16 KB) error")
    for (n in listOf(1_000, 10_000, 100_000, 1_000_000)) {
        val small = Hll(10); val big = Hll(14)
        for (i in 0 until n) for (repeat in 0 until 3) {        // every user shows up 3 times
            small.add("user-$i"); big.add("user-$i")
        }
        val e1 = small.estimate(); val e2 = big.estimate()
        println("%-10d %10.0f %+6.2f%%  %10.0f %+6.2f%%".format(n, e1, 100 * (e1 - n) / n, e2, 100 * (e2 - n) / n))
    }
    println("expected standard error 1.04/sqrt(m): %.2f%% and %.2f%%".format(104 / Math.sqrt(1024.0), 104 / Math.sqrt(16384.0)))
}
