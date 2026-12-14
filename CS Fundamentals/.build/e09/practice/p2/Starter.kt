data class Confusion(val tp: Int, val fp: Int, val fn: Int, val tn: Int) {
    val precision: Double get() = TODO("tp / (tp + fp), or 0.0 when nothing was predicted positive")
    val recall: Double get() = TODO("tp / (tp + fn), or 0.0 when there are no actual positives")
    val f1: Double get() = TODO("harmonic mean of precision and recall, or 0.0")
}

fun confusion(scores: DoubleArray, labels: BooleanArray, threshold: Double): Confusion {
    TODO("count tp, fp, fn, tn: score >= threshold means predicted positive")
}
