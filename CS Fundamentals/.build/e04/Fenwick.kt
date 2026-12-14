// Fenwick tree (binary indexed tree): prefix sums of an array that keeps changing.
// Both operations walk O(log n) indices, steered by the lowest set bit, i and -i (L48).
import kotlin.random.Random

class Fenwick(val n: Int) {
    private val t = LongArray(n + 1)                     // 1-based: t[i] holds the sum of a(i - lowbit(i), i]
    fun add(index: Int, delta: Long) {                   // a[index] += delta, index 0-based
        var i = index + 1
        while (i <= n) { t[i] += delta; i += i and -i }  // climb to every node whose range covers i
    }
    fun prefixSum(count: Int): Long {                    // a[0] + … + a[count - 1]
        var i = count
        var s = 0L
        while (i > 0) { s += t[i]; i -= i and -i }       // strip the lowest bit: jump to the previous range
        return s
    }
    fun rangeSum(from: Int, to: Int) = prefixSum(to) - prefixSum(from)   // [from, to), as in L50
}

fun bits(i: Int) = Integer.toBinaryString(i).padStart(5, '0')

fun main() {
    println(" i  binary    lowbit  t[i] covers")
    for (i in 1..12) {
        val low = i and -i
        println("%2d  %s  %8d  a[%d..%d]".format(i, bits(i), low, i - low, i - 1))
    }
    var i = 13
    val down = mutableListOf<Int>()
    while (i > 0) { down += i; i -= i and -i }
    println("prefixSum(13) reads t$down")
    i = 6
    val up = mutableListOf<Int>()
    while (i <= 16) { up += i; i += i and -i }
    println("add(index 5) updates t$up (n = 16)")

    val rnd = Random(48)
    val n = 1000
    val f = Fenwick(n)
    val a = LongArray(n)
    repeat(100_000) {
        if (rnd.nextBoolean()) {
            val k = rnd.nextInt(n); val d = rnd.nextLong(-100, 101)
            f.add(k, d); a[k] += d
        } else {
            val from = rnd.nextInt(0, n + 1); val to = rnd.nextInt(from, n + 1)
            var s = 0L
            for (k in from until to) s += a[k]
            check(f.rangeSum(from, to) == s) { "range [$from, $to)" }
        }
    }
    println("100,000 random adds and range sums agree with a plain array")
}
