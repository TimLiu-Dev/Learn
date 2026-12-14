import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToLong

// Why averages lie, and two ways to get percentiles from buckets instead of keeping every value.

// Log-linear ("HDR-style") buckets: exact below 2^bits, then 2^bits sub-buckets per power of two.
class LogLinear(private val bits: Int) {
    private val sub = 1 shl bits
    private val counts = LongArray(64 * 256)
    private var total = 0L

    fun index(v: Long): Int {
        if (v < sub) return v.toInt()                          // small values get their own bucket
        val shift = (63 - v.countLeadingZeroBits()) - bits
        return sub + shift * sub + ((v shr shift) - sub).toInt()
    }
    fun lower(i: Int): Long = if (i < sub) i.toLong() else ((i - sub) % sub + sub).toLong() shl ((i - sub) / sub)
    fun upper(i: Int): Long = if (i < sub) i.toLong() else lower(i) + (1L shl ((i - sub) / sub)) - 1

    fun record(v: Long) { counts[index(v)]++; total++ }
    fun used() = counts.count { it > 0 }

    fun quantile(q: Double): Long {
        val rank = ceil(q * total).toLong()
        var seen = 0L
        for (i in counts.indices) {
            seen += counts[i]
            if (seen >= rank) return (lower(i) + upper(i)) / 2  // the bucket's middle
        }
        error("empty")
    }
}

// Prometheus-style fixed buckets with linear interpolation inside the bucket (like histogram_quantile)
fun fixedQuantile(sortedMicros: LongArray, boundsMs: DoubleArray, q: Double): Double {
    var j = 0
    val cum = LongArray(boundsMs.size) { b ->
        while (j < sortedMicros.size && sortedMicros[j] <= boundsMs[b] * 1000) j++
        j.toLong()
    }
    val rank = q * sortedMicros.size
    for (b in boundsMs.indices) if (cum[b] >= rank) {
        val lo = if (b == 0) 0.0 else boundsMs[b - 1]
        val below = if (b == 0) 0.0 else cum[b - 1].toDouble()
        return lo + (boundsMs[b] - lo) * (rank - below) / (cum[b] - below)
    }
    return boundsMs.last()
}

fun exact(sorted: LongArray, q: Double) = sorted[ceil(q * sorted.size).toInt() - 1]
fun fmt(q: Double) = when (q) { 0.5 -> "50"; 0.99 -> "99"; else -> "99.9" }

fun main() {
    val r = Random(42)
    val n = 1_000_000
    val micros = LongArray(n) {
        val slow = r.nextDouble() < 0.03                        // 3% take the slow path (cache miss, retry, GC)
        val ms = if (slow) exp(ln(600.0) + 0.25 * r.nextGaussian()) else exp(ln(20.0) + 0.35 * r.nextGaussian())
        maxOf(1L, (ms * 1000).roundToLong())
    }
    val sorted = micros.sortedArray()
    val mean = micros.average() / 1000
    val near = micros.count { abs(it / 1000.0 - mean) <= mean * 0.1 }
    println("== 1,000,000 request latencies, exact (all values kept and sorted)")
    println("mean %.1f ms   p50 %.1f   p90 %.1f   p99 %.1f   p99.9 %.1f   max %.1f".format(mean,
        exact(sorted, 0.5) / 1000.0, exact(sorted, 0.9) / 1000.0, exact(sorted, 0.99) / 1000.0,
        exact(sorted, 0.999) / 1000.0, sorted[n - 1] / 1000.0))
    println("requests within 10%% of the mean: %.2f%%".format(100.0 * near / n))

    println()
    println("== Fixed buckets (Prometheus defaults, in ms), linear interpolation")
    val bounds = doubleArrayOf(5.0, 10.0, 25.0, 50.0, 100.0, 250.0, 500.0, 1000.0, 2500.0, 5000.0, 10000.0)
    for (q in listOf(0.5, 0.99)) {
        val est = fixedQuantile(sorted, bounds, q)
        val truth = exact(sorted, q) / 1000.0
        println("p%-4s estimate %7.1f ms   true %7.1f ms   error %+6.1f%%".format(fmt(q), est, truth, 100 * (est - truth) / truth))
    }

    println()
    println("== Log-linear buckets, values in microseconds")
    for (bits in listOf(3, 5, 7)) {
        val h = LogLinear(bits)
        micros.forEach(h::record)
        val line = StringBuilder("%3d sub-buckets, %4d in use:".format(1 shl bits, h.used()))
        for (q in listOf(0.5, 0.99, 0.999)) {
            val est = h.quantile(q) / 1000.0
            val truth = exact(sorted, q) / 1000.0
            line.append("  p%s %.1f (%+.2f%%)".format(fmt(q), est, 100 * (est - truth) / truth))
        }
        println(line)
    }
}
