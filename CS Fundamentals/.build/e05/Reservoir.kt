import java.util.Random

// Algorithm R: a uniform sample of k items from a stream whose length you don't know in advance.
fun <T> reservoir(stream: Sequence<T>, k: Int, rnd: Random): List<T> {
    val sample = ArrayList<T>(k)
    stream.forEachIndexed { i, item ->                     // i = how many items came before this one
        if (i < k) sample += item                          // the first k fill the reservoir
        else {
            val j = rnd.nextInt(i + 1)                     // 0..i: keep the new item with probability k / (i + 1)
            if (j < k) sample[j] = item                    // ...evicting a uniformly chosen old one
        }
    }
    return sample
}

// The same with an off-by-one: nextInt(i) instead of nextInt(i + 1).
fun <T> reservoirBuggy(stream: Sequence<T>, k: Int, rnd: Random): List<T> {
    val sample = ArrayList<T>(k)
    stream.forEachIndexed { i, item ->
        if (i < k) sample += item
        else { val j = rnd.nextInt(i); if (j < k) sample[j] = item }
    }
    return sample
}

fun chiSquare(counts: IntArray, expected: Double) = counts.sumOf { (it - expected) * (it - expected) / expected }

fun main() {
    val rnd = Random(5)
    val n = 10; val k = 3; val trials = 30_000
    val samplers = listOf<Pair<String, (Sequence<Int>, Int, Random) -> List<Int>>>(
        "algorithm R" to ::reservoir, "off-by-one" to ::reservoirBuggy)
    for ((name, sampler) in samplers) {
        val counts = IntArray(n)
        repeat(trials) { for (x in sampler((0 until n).asSequence(), k, rnd)) counts[x]++ }
        val expected = trials.toDouble() * k / n           // every item should be picked k/n of the time
        println("$name: ${counts.toList()}")
        println("  expected %.0f each, chi-square %.1f (5%% critical value for 9 df: 16.919)".format(expected, chiSquare(counts, expected)))
    }
}
