import java.util.Locale
import java.util.Random

// C = A * B for n x n row-major matrices, two loop orders. Same arithmetic, different memory walk.
fun ijk(a: DoubleArray, b: DoubleArray, n: Int): DoubleArray {
    val c = DoubleArray(n * n)
    for (i in 0 until n) for (j in 0 until n) {
        var sum = 0.0
        for (k in 0 until n) sum += a[i * n + k] * b[k * n + j]   // walks DOWN a column of b: stride n
        c[i * n + j] = sum
    }
    return c
}

fun ikj(a: DoubleArray, b: DoubleArray, n: Int): DoubleArray {
    val c = DoubleArray(n * n)
    for (i in 0 until n) for (k in 0 until n) {
        val aik = a[i * n + k]
        for (j in 0 until n) c[i * n + j] += aik * b[k * n + j]  // walks ALONG rows of b and c: stride 1
    }
    return c
}

fun bestMs(runs: Int, work: () -> DoubleArray): Pair<Double, Double> {
    var best = Long.MAX_VALUE
    var check = 0.0
    repeat(runs) {
        val t = System.nanoTime()
        val c = work()
        best = minOf(best, System.nanoTime() - t)
        check = c.sum()                                         // use the result so the JIT can't drop it
    }
    return Pair(best / 1e6, check)
}

fun main() {
    val rnd = Random(29)
    for (n in intArrayOf(256, 512, 1024)) {
        val a = DoubleArray(n * n) { rnd.nextDouble() }
        val b = DoubleArray(n * n) { rnd.nextDouble() }
        val (t1, s1) = bestMs(3) { ijk(a, b, n) }
        val (t2, s2) = bestMs(3) { ikj(a, b, n) }
        println(String.format(Locale.ROOT, "n=%4d  i-j-k %7.1f ms   i-k-j %6.1f ms   %4.1fx faster   same sum: %b",
            n, t1, t2, t1 / t2, Math.abs(s1 - s2) < 1e-6 * s1))
    }
}
