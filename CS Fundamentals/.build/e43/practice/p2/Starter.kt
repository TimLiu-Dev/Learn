import kotlin.math.pow
import kotlin.math.sqrt

// Adam's state for n weights: running means of the gradient (m) and of its square (v)
class Adam(n: Int, val lr: Double = 0.001, val beta1: Double = 0.9, val beta2: Double = 0.999, val eps: Double = 1e-8) {
    val m = DoubleArray(n)
    val v = DoubleArray(n)
    var t = 0

    fun step(w: DoubleArray, g: DoubleArray) {
        TODO("t++, then update m[i] and v[i], bias-correct them, and move w[i]")
    }
}
