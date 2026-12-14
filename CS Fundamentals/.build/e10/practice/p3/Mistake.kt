import kotlin.math.exp

fun softmax(logits: DoubleArray, temperature: Double): DoubleArray {
    val max = logits.max()
    val e = DoubleArray(logits.size) { exp((logits[it] - max) / temperature) }
    val sum = e.sum()
    return DoubleArray(e.size) { e[it] / sum }
}

// Stops BEFORE the token that would cross p, so the kept set can total less than p.
fun topP(probs: DoubleArray, p: Double): DoubleArray {
    val kept = DoubleArray(probs.size)
    var total = 0.0
    for (i in probs.indices.sortedByDescending { probs[it] }) {
        if (total + probs[i] > p) break
        kept[i] = probs[i]
        total += probs[i]
    }
    return DoubleArray(kept.size) { kept[it] / total }
}
