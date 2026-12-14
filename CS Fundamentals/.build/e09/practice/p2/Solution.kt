data class Confusion(val tp: Int, val fp: Int, val fn: Int, val tn: Int) {
    val precision: Double get() = if (tp + fp == 0) 0.0 else tp.toDouble() / (tp + fp)
    val recall: Double get() = if (tp + fn == 0) 0.0 else tp.toDouble() / (tp + fn)
    val f1: Double get() = if (precision + recall == 0.0) 0.0 else 2 * precision * recall / (precision + recall)
}

fun confusion(scores: DoubleArray, labels: BooleanArray, threshold: Double): Confusion {
    var tp = 0; var fp = 0; var fn = 0; var tn = 0
    for (i in scores.indices) {
        val predicted = scores[i] >= threshold
        when {
            predicted && labels[i] -> tp++
            predicted -> fp++
            labels[i] -> fn++
            else -> tn++
        }
    }
    return Confusion(tp, fp, fn, tn)
}
