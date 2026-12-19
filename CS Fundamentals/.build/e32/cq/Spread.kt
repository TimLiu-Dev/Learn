import java.util.Locale
import java.util.Random

fun variance(xs: DoubleArray): Double { val m = xs.average(); return xs.sumOf { (it - m) * (it - m) } / (xs.size - 1) }

fun main() {
    val rnd = Random(1)
    val x = DoubleArray(100_000) { rnd.nextDouble() }       // uniform(0, 1): variance 1/12 ≈ 0.083
    val y = DoubleArray(100_000) { rnd.nextDouble() }       // another, independent of x
    val twice = DoubleArray(x.size) { x[it] + x[it] }
    val sum = DoubleArray(x.size) { x[it] + y[it] }
    println(String.format(Locale.ROOT, "%.2f %.2f", variance(twice), variance(sum)))
}
