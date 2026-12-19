import java.util.Locale
import kotlin.math.abs

var ops = 0L                                                    // multiply-subtracts, counted for the cost table

// Solves A x = b for an n x n row-major A. Copies its inputs; pivot = true swaps in the largest pivot.
fun solve(aIn: DoubleArray, bIn: DoubleArray, pivot: Boolean = true, trace: Boolean = false): DoubleArray {
    val n = bIn.size
    val a = aIn.copyOf()
    val b = bIn.copyOf()
    for (col in 0 until n) {
        if (pivot) {                                            // partial pivoting: biggest |a[r, col]| at or below the diagonal
            var best = col
            for (r in col + 1 until n) if (abs(a[r * n + col]) > abs(a[best * n + col])) best = r
            if (best != col) {
                for (j in 0 until n) a[col * n + j] = a[best * n + j].also { a[best * n + j] = a[col * n + j] }
                b[col] = b[best].also { b[best] = b[col] }
            }
        }
        val p = a[col * n + col]
        require(p != 0.0) { "zero pivot in column $col: the matrix is singular (or needs a row swap)" }
        for (r in col + 1 until n) {                            // clear everything below the pivot
            val m = a[r * n + col] / p
            for (j in col until n) { a[r * n + j] -= m * a[col * n + j]; ops++ }
            b[r] -= m * b[col]
        }
        if (trace && col < n - 1) println("after column $col: " + (0 until n).joinToString(" | ") { r ->
            (0 until n).joinToString(" ") { j -> f2(a[r * n + j]) } + " : " + f2(b[r]) })
    }
    val x = DoubleArray(n)                                      // back substitution, last row first
    for (r in n - 1 downTo 0) {
        var s = b[r]
        for (j in r + 1 until n) s -= a[r * n + j] * x[j]
        x[r] = s / a[r * n + r]
    }
    return x
}

fun f2(v: Double) = String.format(Locale.ROOT, "%.2f", v + 0.0)  // + 0.0 turns -0.0 into 0.0

fun main() {
    //  2x +  y -  z =   8
    // -3x -  y + 2z = -11
    // -2x +  y + 2z =  -3
    val a = doubleArrayOf(2.0, 1.0, -1.0, -3.0, -1.0, 2.0, -2.0, 1.0, 2.0)
    val b = doubleArrayOf(8.0, -11.0, -3.0)
    val x = solve(a, b, trace = true)
    println("x = " + x.joinToString(", ") { f2(it) })

    val tiny = doubleArrayOf(1e-20, 1.0, 1.0, 1.0)             // 1e-20 x + y = 1,  x + y = 2: the answer is very close to (1, 1)
    val rhs = doubleArrayOf(1.0, 2.0)
    println("no pivoting:   " + solve(tiny, rhs, pivot = false).joinToString(", ") { f2(it) })
    println("with pivoting: " + solve(tiny, rhs).joinToString(", ") { f2(it) })

    for (n in intArrayOf(100, 200, 400)) {
        val m = DoubleArray(n * n) { if (it / n == it % n) n.toDouble() else 1.0 / (1 + it % 7) }
        ops = 0
        solve(m, DoubleArray(n) { 1.0 })
        println(String.format(Locale.ROOT, "n=%3d  multiply-subtracts %,11d   n^3/3 = %,11d", n, ops, n.toLong() * n * n / 3))
    }
}
