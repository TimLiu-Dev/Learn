import java.util.Locale
import kotlin.math.exp
import kotlin.math.sqrt

fun show(name: String, m: Array<DoubleArray>) {
    println(name)
    for (row in m) println("  " + row.joinToString("  ") { String.format(Locale.ROOT, "%6.3f", it) })
}

fun matmul(a: Array<DoubleArray>, b: Array<DoubleArray>) =
    Array(a.size) { i -> DoubleArray(b[0].size) { j -> a[i].indices.sumOf { k -> a[i][k] * b[k][j] } } }

fun main() {
    // Three tokens ("the", "cat", "sat"), each already an embedding of 3 numbers.
    val x = arrayOf(doubleArrayOf(1.0, 0.0, 1.0), doubleArrayOf(0.0, 2.0, 0.0), doubleArrayOf(1.0, 1.0, 1.0))
    // Projection matrices a real model would learn (made up here), d_k = 2.
    val wq = arrayOf(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 1.0), doubleArrayOf(1.0, 0.0))
    val wk = arrayOf(doubleArrayOf(0.0, 1.0), doubleArrayOf(1.0, 0.0), doubleArrayOf(1.0, 1.0))
    val wv = arrayOf(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 1.0), doubleArrayOf(0.5, 0.5))
    val q = matmul(x, wq); val k = matmul(x, wk); val v = matmul(x, wv)
    show("Q = X Wq", q); show("K = X Wk", k); show("V = X Wv", v)

    // scores[i][j] = q_i . k_j / sqrt(d_k); a token may only look at itself and earlier tokens.
    val scores = Array(3) { i -> DoubleArray(3) { j ->
        if (j > i) Double.NEGATIVE_INFINITY else (0 until 2).sumOf { q[i][it] * k[j][it] } / sqrt(2.0)
    } }
    show("scores = Q K^T / sqrt(2), future masked", scores)

    // Softmax each row: exp, then divide by the row sum. exp(-inf) = 0, so masked weights vanish.
    val weights = Array(3) { i ->
        val max = scores[i].max()
        val e = DoubleArray(3) { exp(scores[i][it] - max) }
        DoubleArray(3) { e[it] / e.sum() }
    }
    show("weights = softmax(scores)", weights)
    show("output = weights V", matmul(weights, v))
}
