import java.util.Random

// Estimate the median of a long stream from a reservoir sample, then check against the exact answer.
fun IntArray.swap(i: Int, j: Int) { val t = this[i]; this[i] = this[j]; this[j] = t }

fun select(a: IntArray, k: Int, rnd: Random): Int {        // quickselect with random pivots
    var lo = 0; var hi = a.size - 1
    while (lo < hi) {
        a.swap(lo + rnd.nextInt(hi - lo + 1), hi)
        val pivot = a[hi]
        var i = lo
        for (j in lo until hi) if (a[j] < pivot) { a.swap(i, j); i++ }
        a.swap(i, hi)
        when {
            k == i -> return a[i]
            k < i -> hi = i - 1
            else -> lo = i + 1
        }
    }
    return a[lo]
}

fun main() {
    val rnd = Random(5)
    val n = 1_000_000; val k = 1_001
    // A skewed stream: response times in ms, mostly small with a long tail.
    val stream = IntArray(n) { (-200.0 * Math.log(1 - rnd.nextDouble())).toInt() }
    val sample = IntArray(k)
    for (i in 0 until n) {                                 // Algorithm R, one pass
        if (i < k) sample[i] = stream[i]
        else { val j = rnd.nextInt(i + 1); if (j < k) sample[j] = stream[i] }
    }
    val estimate = select(sample, k / 2, rnd)
    val exact = select(stream.copyOf(), n / 2, rnd)
    val below = stream.count { it < estimate }
    println("sample median $estimate ms, exact median $exact ms")
    println("the estimate sits at the %.1f%% point of the full stream".format(100.0 * below / n))
}
