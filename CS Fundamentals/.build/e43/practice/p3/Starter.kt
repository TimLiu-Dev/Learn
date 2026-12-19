import kotlin.math.exp
import kotlin.math.ln

fun softmax(z: DoubleArray): DoubleArray {
    TODO("subtract the max logit, exponentiate, divide by the sum")
}

fun crossEntropy(z: DoubleArray, target: Int): Double {
    TODO("minus the log of the target's probability")
}

fun gradient(z: DoubleArray, target: Int): DoubleArray {
    TODO("softmax(z), then subtract 1 at the target")
}
