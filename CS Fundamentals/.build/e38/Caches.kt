// A set-associative cache with LRU replacement, fed address traces recorded from real loops.
class Cache(val sizeBytes: Int, val blockBytes: Int, val ways: Int) {
    val sets = sizeBytes / (blockBytes * ways)
    private val tags = Array(sets) { LongArray(ways) { -1L } }   // each set: most recently used first
    var hits = 0L; private set
    var misses = 0L; private set

    fun access(address: Long): Boolean {
        val block = address / blockBytes                 // drop the offset bits
        val row = tags[(block % sets).toInt()]           // index bits pick the set
        val tag = block / sets                           // the rest is the tag
        var i = row.indexOf(tag)
        val hit = i >= 0
        if (!hit) i = ways - 1                           // miss: evict the least recently used
        for (k in i downTo 1) row[k] = row[k - 1]        // shift the others down...
        row[0] = tag                                     // ...and put this one first
        if (hit) hits++ else misses++
        return hit
    }

    val hitRate get() = 100.0 * hits / (hits + misses)
}

// Traces: the byte addresses a loop touches, in order. Arrays of 4-byte ints, 8-byte doubles.
fun rowMajor(n: Int) = buildList { for (i in 0 until n) for (j in 0 until n) add(4L * (i * n + j)) }
fun columnMajor(n: Int) = buildList { for (j in 0 until n) for (i in 0 until n) add(4L * (i * n + j)) }
fun twoArrays(n: Int, gap: Long) = buildList {        // a[i] += b[i], with b placed gap bytes after a
    for (i in 0 until n) { add(gap + 4L * i); add(4L * i); add(4L * i) }
}
fun matmul(n: Int, ikj: Boolean) = buildList {         // C += A * B, n x n doubles, A at 0, B and C after it
    val a = 0L; val b = 8L * n * n; val c = 16L * n * n
    fun at(base: Long, r: Int, col: Int) = base + 8L * (r * n + col)
    for (i in 0 until n) for (x in 0 until n) for (y in 0 until n) {
        val (k, j) = if (ikj) x to y else y to x
        add(at(a, i, k)); add(at(b, k, j)); add(at(c, i, j)); add(at(c, i, j))
    }
}

fun main() {
    val traces = linkedMapOf(
        "row-major 128x128 int" to rowMajor(128),
        "column-major 128x128 int" to columnMajor(128),
        "a[i] += b[i], 8 KiB apart" to twoArrays(2048, 8192),
        "a[i] += b[i], 8.0625 KiB apart" to twoArrays(2048, 8192 + 64),
        "matmul 64x64 double, ijk" to matmul(64, ikj = false),
        "matmul 64x64 double, ikj" to matmul(64, ikj = true),
    )
    val ways = listOf(1, 2, 4, 128)                      // 128 ways = one set = fully associative
    println("8 KiB cache, 64-byte blocks: hit rate %")
    println("%-32s%9s%9s%9s%9s".format("trace", "direct", "2-way", "4-way", "full"))
    for ((name, trace) in traces) {
        val rates = ways.map { w -> Cache(8192, 64, w).apply { trace.forEach { access(it) } }.hitRate }
        println("%-32s%9.1f%9.1f%9.1f%9.1f".format(name, rates[0], rates[1], rates[2], rates[3]))
    }
}
