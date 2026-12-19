import kotlin.math.exp
import kotlin.math.ln

fun softmax(z: DoubleArray): DoubleArray {
    val max = z.max()                                   // shifting every logit leaves softmax unchanged
    val e = DoubleArray(z.size) { exp(z[it] - max) }   // and keeps every exp at most 1
    val sum = e.sum()
    return DoubleArray(z.size) { e[it] / sum }
}

fun crossEntropy(z: DoubleArray, target: Int): Double = -ln(softmax(z)[target])

fun gradient(z: DoubleArray, target: Int): DoubleArray {
    val g = softmax(z)
    g[target] -= 1.0                                    // p - onehot
    return g
}
