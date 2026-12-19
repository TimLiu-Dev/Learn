import java.util.Locale
import kotlin.math.sqrt

fun step(x: DoubleArray): DoubleArray {
    val y = doubleArrayOf(3 * x[0], 1 * x[1])       // A = [[3, 0], [0, 1]]
    val len = sqrt(y[0] * y[0] + y[1] * y[1])
    return doubleArrayOf(y[0] / len, y[1] / len)
}

fun main() {
    var p = doubleArrayOf(0.0, 1.0)
    var q = doubleArrayOf(0.001, 1.0)
    repeat(20) { p = step(p); q = step(q) }
    println(String.format(Locale.ROOT, "%.2f %.2f | %.2f %.2f", p[0], p[1], q[0], q[1]))
}
