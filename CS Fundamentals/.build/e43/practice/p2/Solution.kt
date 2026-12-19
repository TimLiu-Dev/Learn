import kotlin.math.pow
import kotlin.math.sqrt

// Adam's state for n weights: running means of the gradient (m) and of its square (v)
class Adam(n: Int, val lr: Double = 0.001, val beta1: Double = 0.9, val beta2: Double = 0.999, val eps: Double = 1e-8) {
    val m = DoubleArray(n)
    val v = DoubleArray(n)
    var t = 0

    fun step(w: DoubleArray, g: DoubleArray) {
        t++
        for (i in w.indices) {
            m[i] = beta1 * m[i] + (1 - beta1) * g[i]
            v[i] = beta2 * v[i] + (1 - beta2) * g[i] * g[i]
            val mHat = m[i] / (1 - beta1.pow(t))       // m and v start at 0, so early averages are too small
            val vHat = v[i] / (1 - beta2.pow(t))
            w[i] -= lr * mHat / (sqrt(vHat) + eps)
        }
    }
}
