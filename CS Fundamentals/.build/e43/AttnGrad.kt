import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

const val T = 4      // tokens
const val D = 3      // width of each token vector and of the one attention head

// rows of a T×D or D×D matrix stored flat
fun matmul(a: DoubleArray, b: DoubleArray, rows: Int) = DoubleArray(rows * D) { k ->
    var s = 0.0; for (i in 0 until D) s += a[(k / D) * D + i] * b[i * D + k % D]; s
}

class Head(val x: DoubleArray, val wq: DoubleArray, val wk: DoubleArray, val wv: DoubleArray) {
    val q = matmul(x, wq, T); val k = matmul(x, wk, T); val v = matmul(x, wv, T)
    val att = DoubleArray(T * T)                       // att[t][s] = weight token t puts on token s
    val out = DoubleArray(T * D)
    init {
        for (t in 0 until T) {
            var max = Double.NEGATIVE_INFINITY; var sum = 0.0
            for (s in 0..t) {                          // causal: s > t stays exactly 0
                var dot = 0.0; for (i in 0 until D) dot += q[t * D + i] * k[s * D + i]
                att[t * T + s] = dot / sqrt(D.toDouble()); max = maxOf(max, att[t * T + s])
            }
            for (s in 0..t) { att[t * T + s] = exp(att[t * T + s] - max); sum += att[t * T + s] }
            for (s in 0..t) { att[t * T + s] /= sum; for (i in 0 until D) out[t * D + i] += att[t * T + s] * v[s * D + i] }
        }
    }

    // given dOut, return dQ, dK, dV (each T×D); buggy = forget the "- dot" term of the softmax's derivative
    fun backward(dOut: DoubleArray, buggy: Boolean): Array<DoubleArray> {
        val dq = DoubleArray(T * D); val dk = DoubleArray(T * D); val dv = DoubleArray(T * D); val dAtt = DoubleArray(T)
        for (t in 0 until T) {
            var dot = 0.0
            for (s in 0..t) {
                var g = 0.0
                for (i in 0 until D) { g += dOut[t * D + i] * v[s * D + i]; dv[s * D + i] += att[t * T + s] * dOut[t * D + i] }
                dAtt[s] = g; dot += att[t * T + s] * g
            }
            for (s in 0..t) {
                val dScore = att[t * T + s] * (dAtt[s] - (if (buggy) 0.0 else dot)) / sqrt(D.toDouble())
                for (i in 0 until D) { dq[t * D + i] += dScore * k[s * D + i]; dk[s * D + i] += dScore * q[t * D + i] }
            }
        }
        return arrayOf(dq, dk, dv)
    }
}

// dW = X^T dY for Y = X W
fun weightGrad(x: DoubleArray, dy: DoubleArray) = DoubleArray(D * D) { k ->
    var s = 0.0; for (t in 0 until T) s += x[t * D + k / D] * dy[t * D + k % D]; s
}

fun main() {
    val rnd = Random(5)
    fun randoms(n: Int) = DoubleArray(n) { rnd.nextGaussian() }
    val x = randoms(T * D); val wq = randoms(D * D); val wk = randoms(D * D); val wv = randoms(D * D)
    val r = randoms(T * D)                             // loss = sum(out * r), so dLoss/dOut = r
    fun loss(h: Head) = h.out.indices.sumOf { h.out[it] * r[it] }

    val head = Head(x, wq, wk, wv)
    println("attention weights (row = token, column = token it looks at)")
    for (t in 0 until T) println((0 until T).joinToString(" ") { String.format(Locale.ROOT, "%.3f", head.att[t * T + it]) })

    for (buggy in listOf(false, true)) {
        val (dq, dk, dv) = head.backward(r, buggy)
        val analytic = listOf(weightGrad(x, dq), weightGrad(x, dk), weightGrad(x, dv))
        var worst = 0.0
        for ((m, w) in listOf(wq, wk, wv).withIndex())
            for (i in w.indices) {
                val saved = w[i]; val h = 1e-6
                w[i] = saved + h; val up = loss(Head(x, wq, wk, wv))
                w[i] = saved - h; val down = loss(Head(x, wq, wk, wv))
                w[i] = saved
                val num = (up - down) / (2 * h); val ana = analytic[m][i]
                worst = maxOf(worst, abs(num - ana) / maxOf(abs(num), abs(ana), 1e-12))
            }
        println(String.format(Locale.ROOT, "%s backward: worst relative error over Wq, Wk, Wv = %.1e", if (buggy) "buggy  " else "correct", worst))
    }
}
