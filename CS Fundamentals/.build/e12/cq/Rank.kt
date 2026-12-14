import kotlin.math.sqrt

fun main() {
    val data = listOf(doubleArrayOf(10.0, 9.0), doubleArrayOf(1.0, 0.1))
    val q = doubleArrayOf(1.0, 0.0)
    fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1]
    fun cos(a: DoubleArray, b: DoubleArray) = dot(a, b) / (sqrt(dot(a, a)) * sqrt(dot(b, b)))
    val byDot = data.indices.maxBy { dot(data[it], q) }
    val byCos = data.indices.maxBy { cos(data[it], q) }
    println("dot picks $byDot, cosine picks $byCos")
}
