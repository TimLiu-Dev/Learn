package ondevice

import kotlin.math.sqrt

fun recallAtK(results: List<List<String>>, expected: List<String>, k: Int): Double {
    require(results.size == expected.size && expected.isNotEmpty())
    return results.indices.count { expected[it] in results[it].take(k) }.toDouble() / expected.size
}

fun wordErrorRate(reference: String, hypothesis: String): Double {
    fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\p{N}']+")).filter { it.isNotEmpty() }
    val ref = words(reference)
    val hyp = words(hypothesis)
    require(ref.isNotEmpty())
    var previous = IntArray(hyp.size + 1) { it }
    for (i in 1..ref.size) {
        val current = IntArray(hyp.size + 1)
        current[0] = i
        for (j in 1..hyp.size) {
            val substitute = previous[j - 1] + if (ref[i - 1] == hyp[j - 1]) 0 else 1
            current[j] = minOf(substitute, previous[j] + 1, current[j - 1] + 1)
        }
        previous = current
    }
    return previous.last().toDouble() / ref.size
}

fun passRateInterval(passed: Int, total: Int): ClosedFloatingPointRange<Double> {
    require(total > 0 && passed in 0..total)
    val z = 1.96
    val p = passed.toDouble() / total
    val z2 = z * z / total
    val center = (p + z2 / 2) / (1 + z2)
    val half = z * sqrt(p * (1 - p) / total + z2 / (4 * total)) / (1 + z2)
    return (center - half)..(center + half)
}
