import java.util.Random

var comparisons = 0L

// Quicksort that counts comparisons with the pivot. randomPivot = false always uses the first element.
fun quicksort(a: IntArray, lo: Int, hi: Int, rnd: Random?) {
    if (hi - lo < 1) return
    val p = if (rnd != null) lo + rnd.nextInt(hi - lo + 1) else lo
    a[p] = a[hi].also { a[hi] = a[p] }                       // pivot to the end
    var store = lo
    for (i in lo until hi) {
        comparisons++
        if (a[i] < a[hi]) { a[i] = a[store].also { a[store] = a[i] }; store++ }
    }
    a[store] = a[hi].also { a[hi] = a[store] }
    quicksort(a, lo, store - 1, rnd)
    quicksort(a, store + 1, hi, rnd)
}

fun expected(n: Int): Double {                                // 2(n+1)H_n - 4n
    var h = 0.0
    for (k in 1..n) h += 1.0 / k
    return 2.0 * (n + 1) * h - 4.0 * n
}

fun shuffled(n: Int, rnd: Random): IntArray {
    val a = IntArray(n) { it }
    for (i in n - 1 downTo 1) { val j = rnd.nextInt(i + 1); a[i] = a[j].also { a[j] = a[i] } }
    return a
}

// Freivalds: is A·B = C? Multiply both sides by a random 0/1 vector r and compare A(Br) with Cr.
fun mulVec(m: Array<LongArray>, v: LongArray) = LongArray(m.size) { i -> m[i].indices.sumOf { j -> m[i][j] * v[j] } }

fun freivalds(a: Array<LongArray>, b: Array<LongArray>, c: Array<LongArray>, rnd: Random): Boolean {
    val r = LongArray(a.size) { rnd.nextInt(2).toLong() }
    return mulVec(a, mulVec(b, r)).contentEquals(mulVec(c, r))
}

fun main() {
    val rnd = Random(33)
    println("randomised quicksort: average comparisons vs the proven expectation 2(n+1)H_n - 4n")
    for ((n, trials) in listOf(10 to 10_000, 1000 to 1000, 100_000 to 20)) {
        var sum = 0L; var lo = Long.MAX_VALUE; var hi = 0L
        repeat(trials) {
            comparisons = 0
            quicksort(shuffled(n, rnd), 0, n - 1, rnd)
            sum += comparisons; lo = minOf(lo, comparisons); hi = maxOf(hi, comparisons)
        }
        println("  n=%-6d %5d runs  average %11.1f  expected %11.1f  fewest %d, most %d".format(
            n, trials, sum.toDouble() / trials, expected(n), lo, hi))
    }
    comparisons = 0
    quicksort(IntArray(2000) { it }, 0, 1999, null)
    println("first-element pivot, sorted input, n=2000: $comparisons comparisons = n(n-1)/2")

    val n = 200
    val a = Array(n) { LongArray(n) { rnd.nextInt(10).toLong() } }
    val b = Array(n) { LongArray(n) { rnd.nextInt(10).toLong() } }
    val c = Array(n) { i -> LongArray(n) { j -> (0 until n).sumOf { k -> a[i][k] * b[k][j] } } }
    val wrong = Array(n) { c[it].clone() }
    wrong[123][45] += 1
    val trials = 2000
    println("Freivalds, n = $n: 3n^2 = ${3 * n * n} multiplications per trial, n^3 = ${n * n * n} to recompute A·B")
    println("  correct C: accepted in ${(1..trials).count { freivalds(a, b, c, rnd) }} of $trials trials")
    println("  C with one wrong entry: caught in ${(1..trials).count { !freivalds(a, b, wrong, rnd) }} of $trials trials")
}
