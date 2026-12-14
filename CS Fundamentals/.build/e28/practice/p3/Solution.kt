// Log-linear histogram: exact below 2^bits, then 2^bits equal sub-buckets per power of two.
class LogLinear(private val bits: Int) {
    val sub = 1 shl bits
    val counts = LongArray(64 * sub)
    var total = 0L
        private set

    // The smallest value that lands in bucket i
    fun lowerBound(i: Int): Long =
        if (i < sub) i.toLong() else ((i - sub) % sub + sub).toLong() shl ((i - sub) / sub)

    fun record(v: Long) { counts[index(v)]++; total++ }

    fun index(v: Long): Int {
        if (v < sub) return v.toInt()
        val e = 63 - v.countLeadingZeroBits()            // position of the highest set bit
        val shift = e - bits
        return sub + shift * sub + ((v shr shift) - sub).toInt()
    }

    fun percentile(q: Double): Long {
        val rank = kotlin.math.ceil(q * total).toLong()
        var seen = 0L
        for (i in counts.indices) {
            seen += counts[i]
            if (seen >= rank) return lowerBound(i)
        }
        error("empty histogram")
    }
}
