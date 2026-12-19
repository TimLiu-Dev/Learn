import java.util.Locale
import java.util.Random
import kotlin.math.ceil
import kotlin.math.ln

val rnd = Random(28)

// Nearest-rank percentile: the smallest value with at least q of the data at or below it.
fun percentile(sorted: DoubleArray, q: Double) = sorted[maxOf(0, ceil(q * sorted.size).toInt() - 1)]

// One request: usually 5 ms plus an exponential wait (mean 15 ms); 2% of the time a 1-second stall.
fun request(stallRate: Double) = if (rnd.nextDouble() < stallRate) 1000.0 + 200 * rnd.nextDouble() else 5 - 15 * ln(1 - rnd.nextDouble())

fun f(x: Double) = String.format(Locale.ROOT, "%7.1f", x)

fun summary(name: String, xs: DoubleArray) {
    val s = xs.sortedArray()
    println("   ${name.padEnd(9)} mean ${f(xs.average())}   p50 ${f(percentile(s, 0.50))}   p90 ${f(percentile(s, 0.90))}   p99 ${f(percentile(s, 0.99))}   max ${f(s.last())}")
}

fun main() {
    println("Latencies in ms, 10,000 requests per server")
    val a = DoubleArray(10_000) { request(0.02) }                       // server A: 2% stalls
    val b = DoubleArray(10_000) { request(0.0) }                        // server B: healthy
    summary("server A", a)
    summary("server B", b)
    summary("both", a + b)
    val avgP99 = (percentile(a.sortedArray(), 0.99) + percentile(b.sortedArray(), 0.99)) / 2
    println("   average of the two p99s ${f(avgP99)}   real p99 of all requests ${f(percentile((a + b).sortedArray(), 0.99))}")
    val page = DoubleArray(10_000) { (1..20).maxOf { request(0.02) } }   // a page waits for 20 calls to server A
    println("   a page that makes 20 calls to A: p50 ${f(percentile(page.sortedArray(), 0.50))}   share of pages hitting a stall ${String.format(Locale.ROOT, "%.3f", page.count { it >= 1000 } / 10_000.0)}")
}
