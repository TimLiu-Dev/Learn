import java.util.Locale
import java.util.Random
import kotlin.math.exp

// The model's scores (logits) for the next word after "the cat sat on the".
val WORDS = listOf("mat", "floor", "sofa", "roof", "moon", "banana")
val LOGITS = doubleArrayOf(3.0, 2.2, 1.8, 1.0, -0.5, -2.0)

// softmax(logits / T): a low temperature sharpens the distribution, a high one flattens it.
fun softmax(logits: DoubleArray, temperature: Double): DoubleArray {
    val max = logits.max()
    val e = DoubleArray(logits.size) { exp((logits[it] - max) / temperature) }
    val sum = e.sum()
    return DoubleArray(e.size) { e[it] / sum }
}

// Top-p (nucleus): keep the most likely words until their total reaches p, then renormalise.
fun topP(probs: DoubleArray, p: Double): DoubleArray {
    val order = probs.indices.sortedByDescending { probs[it] }
    val kept = DoubleArray(probs.size)
    var total = 0.0
    for (i in order) {
        kept[i] = probs[i]
        total += probs[i]
        if (total >= p) break
    }
    return DoubleArray(kept.size) { kept[it] / total }
}

fun sample(probs: DoubleArray, rnd: Random): Int {
    val u = rnd.nextDouble()
    var cumulative = 0.0
    for (i in probs.indices) {
        cumulative += probs[i]
        if (u < cumulative) return i
    }
    return probs.indices.last { probs[it] > 0 }
}

fun row(name: String, probs: DoubleArray) =
    println(String.format(Locale.ROOT, "%-14s", name) + probs.joinToString(" ") { String.format(Locale.ROOT, "%6.3f", it) })

fun main() {
    println(String.format(Locale.ROOT, "%-14s", "") + WORDS.joinToString(" ") { String.format(Locale.ROOT, "%6s", it) })
    for (t in listOf(0.5, 1.0, 2.0)) row("T=$t", softmax(LOGITS, t))
    row("T=1.0, p=0.9", topP(softmax(LOGITS, 1.0), 0.9))

    println("greedy: ${WORDS[LOGITS.indices.maxBy { LOGITS[it] }]} every time")
    val rnd = Random(7)
    for ((name, probs) in listOf(
        "T=0.5" to softmax(LOGITS, 0.5),
        "T=1.0" to softmax(LOGITS, 1.0),
        "T=2.0" to softmax(LOGITS, 2.0),
        "T=2.0, p=0.9" to topP(softmax(LOGITS, 2.0), 0.9),
    )) {
        println(String.format(Locale.ROOT, "%-13s", name) + List(10) { WORDS[sample(probs, rnd)] }.joinToString(" "))
    }
}
