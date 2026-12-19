import java.util.Random

// Union-find with a choice of union rule and optional path compression.
// It counts every parent pointer followed by find(), so we can measure the work.
class UF(n: Int, private val bySize: Boolean, private val compress: Boolean) {
    private val parent = IntArray(n) { it }
    private val size = IntArray(n) { 1 }
    var steps = 0L

    fun find(x: Int): Int {
        var r = x
        while (parent[r] != r) { r = parent[r]; steps++ }
        if (compress) {                                  // second pass: point the whole path at the root
            var y = x
            while (parent[y] != r) { val next = parent[y]; parent[y] = r; y = next }
        }
        return r
    }

    fun union(a: Int, b: Int) {
        var ra = find(a); var rb = find(b)
        if (ra == rb) return
        if (bySize && size[ra] > size[rb]) { val t = ra; ra = rb; rb = t }   // ra is the smaller tree
        parent[ra] = rb
        size[rb] += size[ra]
    }

    fun height(): Int = parent.indices.maxOf { v ->
        var d = 0; var x = v
        while (parent[x] != x) { x = parent[x]; d++ }
        d
    }
}

fun main() {
    val n = 1 shl 16
    val naive = UF(n, bySize = false, compress = false)
    for (i in 0 until n - 1) naive.union(i, i + 1)
    println("n = $n, lg n = 16")
    println("naive union, chained:              height ${naive.height()}")

    val pairs = UF(n, bySize = true, compress = false)   // equal sizes every round: the worst case
    var s = 1
    while (s < n) { for (i in 0 until n step 2 * s) pairs.union(i, i + s); s *= 2 }
    println("union by size, pairing rounds:     height ${pairs.height()}")

    val rnd = Random(33)
    var worst = 0
    repeat(200) {
        val uf = UF(n, bySize = true, compress = false)
        repeat(n) { uf.union(rnd.nextInt(n), rnd.nextInt(n)) }
        worst = maxOf(worst, uf.height())
    }
    println("union by size, 200 random runs:    worst height $worst")

    for (compress in listOf(false, true)) {
        val uf = UF(n, bySize = true, compress = compress)
        val r = Random(33)
        var finds = 0
        repeat(1_000_000) {
            if (r.nextInt(4) == 0) uf.union(r.nextInt(n), r.nextInt(n)) else { uf.find(r.nextInt(n)); finds++ }
        }
        println("by size%s: %.3f pointer steps per find() call".format(
            if (compress) " + path compression" else ", no compression  ", uf.steps.toDouble() / (finds + 2.0 * (1_000_000 - finds))))
    }
}
