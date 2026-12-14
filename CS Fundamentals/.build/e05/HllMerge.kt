import kotlin.math.ln
import kotlin.math.pow

// Merging HyperLogLogs: unique users per day, then per two days, without storing a single user id.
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

    // The union of two streams: keep the larger register, as if one sketch had seen both.
    fun merge(other: Hll): Hll {
        require(other.b == b)
        val out = Hll(b)
        for (i in 0 until m) out.reg[i] = maxOf(reg[i], other.reg[i])
        return out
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
    val mon = Hll(14); val tue = Hll(14)
    for (i in 0 until 60_000) mon.add("user-$i")             // Monday: users 0..59,999
    for (i in 40_000 until 100_000) tue.add("user-$i")       // Tuesday: users 40,000..99,999
    val both = mon.merge(tue)
    val inter = mon.estimate() + tue.estimate() - both.estimate()   // inclusion–exclusion
    println("monday   %8.0f  (exact  60000)".format(mon.estimate()))
    println("tuesday  %8.0f  (exact  60000)".format(tue.estimate()))
    println("either   %8.0f  (exact 100000)".format(both.estimate()))
    println("both     %8.0f  (exact  20000)".format(inter))
}
