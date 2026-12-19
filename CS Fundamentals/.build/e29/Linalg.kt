import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

// ---------- the library ----------
fun dot(a: DoubleArray, b: DoubleArray): Double {
    require(a.size == b.size) { "sizes differ: ${a.size} vs ${b.size}" }
    var s = 0.0
    for (i in a.indices) s += a[i] * b[i]
    return s
}
fun norm(a: DoubleArray) = sqrt(dot(a, a))
fun normalize(a: DoubleArray): DoubleArray { val n = norm(a); return DoubleArray(a.size) { a[it] / n } }
fun maxDiff(a: DoubleArray, b: DoubleArray) = a.indices.maxOf { abs(a[it] - b[it]) }

class Matrix(val rows: Int, val cols: Int, val a: DoubleArray = DoubleArray(rows * cols)) {
    operator fun get(i: Int, j: Int) = a[i * cols + j]
    operator fun set(i: Int, j: Int, v: Double) { a[i * cols + j] = v }

    operator fun times(x: DoubleArray): DoubleArray {
        require(cols == x.size) { "${rows}x$cols times a vector of ${x.size}" }
        return DoubleArray(rows) { i -> var s = 0.0; for (k in 0 until cols) s += this[i, k] * x[k]; s }
    }

    operator fun times(b: Matrix): Matrix {                     // i-k-j: the inner loop walks rows, stride 1
        require(cols == b.rows) { "${rows}x$cols times ${b.rows}x${b.cols}" }
        val c = Matrix(rows, b.cols)
        for (i in 0 until rows) for (k in 0 until cols) {
            val aik = this[i, k]
            for (j in 0 until b.cols) c.a[i * b.cols + j] += aik * b.a[k * b.cols + j]
        }
        return c
    }

    fun transpose() = Matrix(cols, rows).also { t -> for (i in 0 until rows) for (j in 0 until cols) t[j, i] = this[i, j] }
    fun maxDiff(o: Matrix) = maxDiff(a, o.a)

    companion object {
        fun identity(n: Int) = Matrix(n, n).also { m -> for (i in 0 until n) m[i, i] = 1.0 }
        fun random(r: Int, c: Int, rnd: Random) = Matrix(r, c, DoubleArray(r * c) { rnd.nextDouble() * 2 - 1 })
    }
}

// Gaussian elimination with partial pivoting; leaves a and b untouched.
fun solve(m: Matrix, bIn: DoubleArray): DoubleArray {
    val n = m.rows
    require(m.cols == n && bIn.size == n)
    val a = m.a.copyOf()
    val b = bIn.copyOf()
    for (col in 0 until n) {
        var best = col
        for (r in col + 1 until n) if (abs(a[r * n + col]) > abs(a[best * n + col])) best = r
        require(a[best * n + col] != 0.0) { "singular matrix" }
        if (best != col) {
            for (j in 0 until n) a[col * n + j] = a[best * n + j].also { a[best * n + j] = a[col * n + j] }
            b[col] = b[best].also { b[best] = b[col] }
        }
        for (r in col + 1 until n) {
            val f = a[r * n + col] / a[col * n + col]
            for (j in col until n) a[r * n + j] -= f * a[col * n + j]
            b[r] -= f * b[col]
        }
    }
    val x = DoubleArray(n)
    for (r in n - 1 downTo 0) {
        var s = b[r]
        for (j in r + 1 until n) s -= a[r * n + j] * x[j]
        x[r] = s / a[r * n + r]
    }
    return x
}

class Eigen(val vector: DoubleArray, val value: Double, val steps: Int)

// Power iteration: multiply and rescale until the direction stops changing.
fun powerIteration(m: Matrix, start: DoubleArray, tol: Double = 1e-12, maxSteps: Int = 10_000): Eigen {
    var x = normalize(start)
    for (step in 1..maxSteps) {
        val next = normalize(m * x)
        if (maxDiff(next, x) < tol) return Eigen(next, dot(next, m * next), step)
        x = next
    }
    error("no convergence in $maxSteps steps")
}

// ---------- property tests ----------
fun e(v: Double) = String.format(Locale.ROOT, "%.1e", v)

fun main() {
    val rnd = Random(2029)
    var assoc = 0.0; var ident = 0.0; var trans = 0.0; var solved = 0.0; var resid = 0.0
    repeat(200) {
        val (p, q, r, s) = List(4) { rnd.nextInt(8) + 1 }
        val a = Matrix.random(p, q, rnd); val b = Matrix.random(q, r, rnd); val c = Matrix.random(r, s, rnd)
        assoc = max(assoc, ((a * b) * c).maxDiff(a * (b * c)))
        ident = max(ident, (a * Matrix.identity(q)).maxDiff(a))
        trans = max(trans, (a * b).transpose().maxDiff(b.transpose() * a.transpose()))
        val sq = Matrix.random(p, p, rnd)
        val x = DoubleArray(p) { rnd.nextDouble() * 2 - 1 }
        solved = max(solved, maxDiff(solve(sq, sq * x), x))
        val pos = Matrix(p, p, DoubleArray(p * p) { rnd.nextDouble() + 0.01 })   // all entries positive
        val eig = powerIteration(pos, DoubleArray(p) { 1.0 })
        resid = max(resid, maxDiff(pos * eig.vector, DoubleArray(p) { eig.value * eig.vector[it] }))
    }
    println("200 random cases, worst error seen:")
    println("  (AB)C vs A(BC)      ${e(assoc)}  ${if (assoc < 1e-12) "PASS" else "FAIL"}")
    println("  A*I vs A            ${e(ident)}  ${if (ident == 0.0) "PASS" else "FAIL"}")
    println("  (AB)^T vs B^T A^T   ${e(trans)}  ${if (trans < 1e-12) "PASS" else "FAIL"}")
    println("  solve(A, A*x) vs x  ${e(solved)}  ${if (solved < 1e-9) "PASS" else "FAIL"}")
    println("  A*v vs lambda*v     ${e(resid)}  ${if (resid < 1e-9) "PASS" else "FAIL"}")

    // ---------- PageRank ----------
    val names = listOf("A", "B", "C", "D", "E", "F")
    val links = mapOf(0 to listOf(1, 2), 1 to listOf(2), 2 to listOf(0), 3 to listOf(2), 4 to listOf(2, 3), 5 to listOf(0, 4))
    val n = names.size
    val d = 0.85
    val g = Matrix(n, n)                                        // g[to, from] = d / outdegree(from) + (1 - d) / n
    for (from in 0 until n) for (to in 0 until n) g[to, from] = (1 - d) / n
    for ((from, outs) in links) for (to in outs) g[to, from] += d / outs.size
    val pr = powerIteration(g, DoubleArray(n) { 1.0 })
    val rank = pr.vector.let { v -> val s = v.sum(); DoubleArray(n) { v[it] / s } }   // rescale so the ranks sum to 1
    println("PageRank by power iteration: ${pr.steps} steps, eigenvalue ${String.format(Locale.ROOT, "%.6f", pr.value)}")
    // The same ranks as a linear system: (I - dM) r = (1 - d)/n * 1
    val sys = Matrix.identity(n)
    for ((from, outs) in links) for (to in outs) sys[to, from] -= d / outs.size
    val direct = solve(sys, DoubleArray(n) { (1 - d) / n })
    for (i in rank.indices.sortedByDescending { rank[it] })
        println(String.format(Locale.ROOT, "  %s  %.4f   in-links %d   solve() gives %.4f", names[i], rank[i], links.values.count { i in it }, direct[i]))
    println("ranks sum to ${String.format(Locale.ROOT, "%.4f", rank.sum())}, methods agree within ${e(maxDiff(rank, direct))}")
}
