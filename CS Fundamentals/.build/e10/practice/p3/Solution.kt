import kotlin.math.exp

// softmax(logits / T), computed safely.
fun softmax(logits: DoubleArray, temperature: Double): DoubleArray {
    val max = logits.max()
    val e = DoubleArray(logits.size) { exp((logits[it] - max) / temperature) }   // largest term is exp(0) = 1
    val sum = e.sum()
    return DoubleArray(e.size) { e[it] / sum }
}

// Nucleus (top-p) filtering: the smallest set of most likely tokens whose total is at least p.
fun topP(probs: DoubleArray, p: Double): DoubleArray {
    val kept = DoubleArray(probs.size)
    var total = 0.0
    for (i in probs.indices.sortedByDescending { probs[it] }) {
        kept[i] = probs[i]
        total += probs[i]
        if (total >= p) break            // the token that crosses p stays in
    }
    return DoubleArray(kept.size) { kept[it] / total }
}
