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

    fun index(v: Long): Int =
        TODO("v itself below sub; else sub + shift * sub + ((v shr shift) - sub)")

    fun percentile(q: Double): Long =
        TODO("lowerBound of the bucket holding the ceil(q * total)-th value")
}
