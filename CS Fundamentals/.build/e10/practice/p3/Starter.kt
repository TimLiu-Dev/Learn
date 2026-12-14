// softmax(logits / T), computed safely.
fun softmax(logits: DoubleArray, temperature: Double): DoubleArray {
    TODO("exp((logit - max) / T) for each, then divide by the sum")
}

// Nucleus (top-p) filtering: the smallest set of most likely tokens whose total is at least p.
fun topP(probs: DoubleArray, p: Double): DoubleArray {
    TODO("sort indices by probability, keep until the running total reaches p, renormalise")
}
