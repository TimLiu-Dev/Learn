// Requests per minute: late events add to a minute, and the dashboard asks for the total and
// the peak minute over any range. A Fenwick tree answers totals, a max segment tree answers peaks.
import kotlin.random.Random

interface Metrics {
    fun record(minute: Int, count: Long)                 // add count to that minute
    fun total(from: Int, to: Int): Long                  // sum over [from, to)
    fun peak(from: Int, to: Int): Long                   // max over [from, to), 0 if empty
}

class TreeMetrics(private val n: Int) : Metrics {
    private val fen = LongArray(n + 1)
    private val value = LongArray(n)                     // current count per minute
    private val seg = LongArray(2 * n)                   // max segment tree; counts start at 0
    override fun record(minute: Int, count: Long) {
        var i = minute + 1
        while (i <= n) { fen[i] += count; i += i and -i }
        value[minute] += count
        var j = minute + n
        seg[j] = value[minute]
        while (j > 1) { j /= 2; seg[j] = maxOf(seg[2 * j], seg[2 * j + 1]) }
    }
    private fun prefix(count: Int): Long {
        var i = count; var s = 0L
        while (i > 0) { s += fen[i]; i -= i and -i }
        return s
    }
    override fun total(from: Int, to: Int) = prefix(to) - prefix(from)
    override fun peak(from: Int, to: Int): Long {
        var res = 0L
        var l = from + n; var r = to + n
        while (l < r) {
            if (l and 1 == 1) res = maxOf(res, seg[l++])
            if (r and 1 == 1) res = maxOf(res, seg[--r])
            l /= 2; r /= 2
        }
        return res
    }
}

class BruteMetrics(n: Int) : Metrics {
    private val value = LongArray(n)
    override fun record(minute: Int, count: Long) { value[minute] += count }
    override fun total(from: Int, to: Int): Long { var s = 0L; for (i in from until to) s += value[i]; return s }
    override fun peak(from: Int, to: Int): Long { var m = 0L; for (i in from until to) m = maxOf(m, value[i]); return m }
}

// One random operation; returns a checksum so the JIT can't skip the work.
fun step(m: Metrics, n: Int, rnd: Random): Long = when (rnd.nextInt(3)) {
    0 -> { m.record(rnd.nextInt(n), rnd.nextLong(1, 100)); 0L }
    1 -> { val a = rnd.nextInt(n + 1); m.total(a, rnd.nextInt(a, n + 1)) }
    else -> { val a = rnd.nextInt(n + 1); m.peak(a, rnd.nextInt(a, n + 1)) }
}

fun nsPerOp(m: Metrics, n: Int, ops: Int): Double {
    val rnd = Random(1)
    var sink = 0L
    val t0 = System.nanoTime()
    repeat(ops) { sink += step(m, n, rnd) }
    val ns = (System.nanoTime() - t0).toDouble() / ops
    check(sink >= 0)
    return ns
}

fun main() {
    val rnd = Random(2026)
    var checked = 0
    repeat(2000) {
        val n = rnd.nextInt(1, 60)
        val tree = TreeMetrics(n); val brute = BruteMetrics(n)
        repeat(100) {
            val seed = rnd.nextInt()
            check(step(tree, n, Random(seed)) == step(brute, n, Random(seed))) { "n=$n" }   // same op on both
            checked++
        }
    }
    println("differential test: $checked random operations, trees agree with brute force")

    repeat(3) { nsPerOp(TreeMetrics(1 shl 12), 1 shl 12, 200_000); nsPerOp(BruteMetrics(1 shl 12), 1 shl 12, 2_000) }   // warm-up
    println("\n        n   tree ns/op   brute ns/op   log2 n")
    for (k in listOf(10, 14, 18, 20)) {
        val n = 1 shl k
        val tree = nsPerOp(TreeMetrics(n), n, 1_000_000)
        val brute = nsPerOp(BruteMetrics(n), n, if (k <= 14) 100_000 else 3_000)
        println("%9d %12.0f %13.0f %8d".format(n, tree, brute, k))
    }
}
