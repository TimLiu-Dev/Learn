// Count inversions (pairs i < j with a[i] > a[j]) in O(n log n) with a Fenwick tree of counts.
import kotlin.random.Random

class Fenwick(private val n: Int) {
    private val t = LongArray(n + 1)
    fun add(index: Int, delta: Long) { var i = index + 1; while (i <= n) { t[i] += delta; i += i and -i } }
    fun prefixSum(count: Int): Long { var i = count; var s = 0L; while (i > 0) { s += t[i]; i -= i and -i }; return s }
}

fun inversions(a: IntArray): Long {
    val sorted = a.distinct().sorted()                   // compress values to ranks 0 until k
    val f = Fenwick(sorted.size)
    var inv = 0L
    for ((seen, x) in a.withIndex()) {
        val r = sorted.binarySearch(x)                   // L18
        inv += seen - f.prefixSum(r + 1)                 // earlier values that are bigger than x
        f.add(r, 1)
    }
    return inv
}

fun bruteInversions(a: IntArray): Long {
    var inv = 0L
    for (i in a.indices) for (j in i + 1 until a.size) if (a[i] > a[j]) inv++
    return inv
}

fun main() {
    println(inversions(intArrayOf(3, 1, 2)))             // (3,1) and (3,2)
    println(inversions(intArrayOf(5, 4, 3, 2, 1)))       // every pair: 10
    println(inversions(intArrayOf(2, 2, 1)))             // equal values aren't inversions: 2
    val rnd = Random(7)
    repeat(1000) {
        val a = IntArray(rnd.nextInt(0, 30)) { rnd.nextInt(-5, 6) }
        check(inversions(a) == bruteInversions(a)) { a.toList().toString() }
    }
    println("1,000 random arrays agree with the O(n²) count")
    val big = IntArray(20_000) { rnd.nextInt() }
    var t0 = System.nanoTime(); val x = bruteInversions(big); val tb = (System.nanoTime() - t0) / 1e6
    t0 = System.nanoTime(); val y = inversions(big); val tf = (System.nanoTime() - t0) / 1e6
    check(x == y)
    println("n = 20,000: $y inversions; brute %.0f ms, Fenwick %.1f ms".format(tb, tf))
}
