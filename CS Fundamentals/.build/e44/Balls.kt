import java.util.Locale
import java.util.Random
import kotlin.math.ln

// Throw n balls into n bins, one at a time. Each ball looks at d random bins and joins the least loaded.
fun allocate(n: Int, d: Int, rnd: Random): IntArray {
    val load = IntArray(n)
    repeat(n) {
        var best = rnd.nextInt(n)
        for (k in 1 until d) {
            val other = rnd.nextInt(n)
            if (load[other] < load[best]) best = other
        }
        load[best]++
    }
    return load
}

fun main() {
    val n = 1_000_000
    println(String.format(Locale.ROOT, "n = %,d: ln n / ln ln n = %.2f, ln ln n / ln 2 = %.2f", n, ln(n.toDouble()) / ln(ln(n.toDouble())), ln(ln(n.toDouble())) / ln(2.0)))
    for (d in 1..2) {
        val load = allocate(n, d, Random(1))
        val counts = IntArray(load.max() + 1)
        for (l in load) counts[l]++
        println("d = $d: max load ${load.max()}; bins with load 0, 1, 2, ...: ${counts.joinToString(" ")}")
    }
}
