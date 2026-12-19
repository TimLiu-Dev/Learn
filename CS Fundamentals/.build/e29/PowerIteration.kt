import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

fun matVec(a: DoubleArray, x: DoubleArray): DoubleArray {      // n x n row-major a, times x
    val n = x.size
    return DoubleArray(n) { i -> (0 until n).sumOf { k -> a[i * n + k] * x[k] } }
}

fun unit(x: DoubleArray): DoubleArray {
    val len = sqrt(x.sumOf { it * it })
    return DoubleArray(x.size) { x[it] / len }
}

fun f4(v: Double) = String.format(Locale.ROOT, "%.4f", v + 0.0)

fun main() {
    val a = doubleArrayOf(2.0, 1.0, 1.0, 2.0)                  // eigenvalues 3 and 1; eigenvectors along (1, 1) and (1, -1)
    val target = unit(doubleArrayOf(1.0, 1.0))
    var x = doubleArrayOf(1.0, 0.0)
    var prev = Double.NaN
    for (step in 1..8) {
        x = unit(matVec(a, x))                                  // multiply, then rescale to length 1
        val lambda = matVec(a, x).zip(x).sumOf { (ax, xi) -> ax * xi }  // x·Ax estimates the eigenvalue
        val err = sqrt((0 until 2).sumOf { (x[it] - target[it]) * (x[it] - target[it]) })
        println("step $step  x = (${f4(x[0])}, ${f4(x[1])})  estimate = ${f4(lambda)}  error = ${String.format(Locale.ROOT, "%.2e", err)}" +
            if (step > 1) "  error/previous = ${f4(err / prev)}" else "")
        prev = err
    }
    var y = unit(doubleArrayOf(1.0, -1.0))                     // start exactly on the OTHER eigenvector
    repeat(8) { y = unit(matVec(a, y)) }
    println("start on (1, -1): after 8 steps x = (${f4(y[0])}, ${f4(y[1])})  -- stuck, it never sees the dominant direction")
    println("|x| stays 1: ${abs(sqrt(x.sumOf { it * it }) - 1) < 1e-12}")
}
