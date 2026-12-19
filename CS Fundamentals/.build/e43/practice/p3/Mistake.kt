// Exponentiates the raw logits: exp(1000) is Infinity, and Infinity / Infinity is NaN.
import kotlin.math.exp
import kotlin.math.ln

fun softmax(z: DoubleArray): DoubleArray {
    val e = DoubleArray(z.size) { exp(z[it]) }
    val sum = e.sum()
    return DoubleArray(z.size) { e[it] / sum }
}

fun crossEntropy(z: DoubleArray, target: Int): Double = -ln(softmax(z)[target])

fun gradient(z: DoubleArray, target: Int): DoubleArray {
    val g = softmax(z)
    g[target] -= 1.0                                    // p - onehot
    return g
}
