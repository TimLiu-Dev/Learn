import kotlin.math.exp

fun softmax(logits: DoubleArray, t: Double): DoubleArray {
    val e = logits.map { exp(it / t) }
    return e.map { it / e.sum() }.toDoubleArray()
}

fun main() {
    val logits = doubleArrayOf(1.0, 3.0, 2.0)
    val cold = softmax(logits, 0.5)
    val hot = softmax(logits, 2.0)
    println("${cold.indices.maxBy { cold[it] }} ${hot.indices.maxBy { hot[it] }}")
}
