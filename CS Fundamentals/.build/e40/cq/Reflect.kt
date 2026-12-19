fun main() {
    val d = doubleArrayOf(1.0, -1.0, 0.0)          // a ray going right and down
    val n = doubleArrayOf(0.0, 1.0, 0.0)           // the floor's normal
    val k = 2 * (d[0] * n[0] + d[1] * n[1] + d[2] * n[2])
    val r = DoubleArray(3) { d[it] - k * n[it] }
    println(r.joinToString(" "))
}
