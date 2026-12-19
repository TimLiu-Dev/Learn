fun main() {
    // move 5 along x, as a 4x4 matrix stored row by row
    val m = doubleArrayOf(1.0, 0.0, 0.0, 5.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0)
    fun apply(v: DoubleArray) = DoubleArray(4) { r -> (0 until 4).sumOf { m[4 * r + it] * v[it] } }
    val point = doubleArrayOf(1.0, 1.0, 0.0, 1.0)
    val normal = doubleArrayOf(1.0, 1.0, 0.0, 0.0)
    println("${apply(point)[0]} ${apply(normal)[0]}")
}
