// A parameterised cache + branch predictor simulator that sweeps its parameters and writes a report.
class Cache(sizeBytes: Int, private val blockBytes: Int, private val ways: Int) {
    private val sets = sizeBytes / (blockBytes * ways)
    private val tags = Array(sets) { LongArray(ways) { -1L } }       // most recently used first
    private var hits = 0L; private var total = 0L
    fun access(address: Long) {
        val block = address / blockBytes
        val row = tags[(block % sets).toInt()]
        val tag = block / sets
        var i = row.indexOf(tag)
        if (i >= 0) hits++ else i = ways - 1
        for (k in i downTo 1) row[k] = row[k - 1]
        row[0] = tag
        total++
    }
    val hitRate get() = 100.0 * hits / total
}

class Gshare(tableBits: Int, private val historyBits: Int) {
    private val counters = IntArray(1 shl tableBits) { 2 }
    private val mask = (1 shl tableBits) - 1
    private var history = 0
    private var right = 0; private var total = 0
    fun step(pc: Int, taken: Boolean) {
        val i = (pc xor history) and mask
        if ((counters[i] >= 2) == taken) right++
        total++
        counters[i] = if (taken) minOf(3, counters[i] + 1) else maxOf(0, counters[i] - 1)
        history = ((history shl 1) or (if (taken) 1 else 0)) and ((1 shl historyBits) - 1)
    }
    val accuracy get() = 100.0 * right / total
}

fun matmulTrace(n: Int, ikj: Boolean): LongArray {                    // C += A * B over n x n doubles
    val t = LongArray(4 * n * n * n); var p = 0
    val b = 8L * n * n; val c = 16L * n * n
    for (i in 0 until n) for (x in 0 until n) for (y in 0 until n) {
        val (k, j) = if (ikj) x to y else y to x
        t[p++] = 8L * (i * n + k); t[p++] = b + 8L * (k * n + j); t[p++] = c + 8L * (i * n + j); t[p++] = c + 8L * (i * n + j)
    }
    return t
}

fun branchTrace(): List<Pair<Int, Boolean>> = buildList {               // three branches, interleaved
    val rnd = java.util.Random(7)
    for (i in 0 until 3000) {
        for (j in 0..4) add(1 to (j < 4))                                // a loop that runs 4 times
        add(2 to (i % 2 == 0))                                           // alternating
        add(3 to (rnd.nextInt(256) >= 128))                              // data-dependent, random
    }
}

fun main() {
    val sizes = listOf(2, 4, 8, 16, 32); val ways = listOf(1, 2, 4, 8)
    for (ikj in listOf(false, true)) {
        val trace = matmulTrace(48, ikj)
        println("matmul 48x48 ${if (ikj) "ikj" else "ijk"}, 64-byte blocks: hit rate %")
        println("%8s".format("size") + ways.joinToString("") { "%8s".format("$it-way") })
        for (kib in sizes) {
            val rates = ways.map { w -> Cache(kib * 1024, 64, w).apply { trace.forEach { access(it) } }.hitRate }
            println("%6d K".format(kib) + rates.joinToString("") { "%8.1f".format(it) })
        }
        val smallest = sizes.firstOrNull { kib -> Cache(kib * 1024, 64, 8).apply { trace.forEach { access(it) } }.hitRate >= 95 }
        println("smallest 8-way cache with >= 95%: ${smallest?.let { "$it KiB" } ?: "none up to 32 KiB"}\n")
    }

    val branches = branchTrace()
    println("gshare, 4096 counters: accuracy by history length")
    val results = (0..12 step 2).map { h -> h to Gshare(12, h).apply { branches.forEach { (pc, t) -> step(pc, t) } }.accuracy }
    results.forEach { (h, acc) -> println("%2d history bits: %5.1f%%".format(h, acc)) }
    val best = results.maxBy { it.second }
    println("best: ${best.first} bits (%.1f%%); the random branch caps it below 100%%".format(best.second))
}
