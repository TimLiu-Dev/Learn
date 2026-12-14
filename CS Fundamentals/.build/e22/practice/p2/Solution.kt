import kotlin.math.ln

fun bm25(tf: Int, df: Int, docs: Int, length: Int, avgLength: Double, k1: Double = 1.2, b: Double = 0.75): Double {
    val idf = ln(1 + (docs - df + 0.5) / (df + 0.5))
    val lengthNorm = (1 - b) + b * length / avgLength
    return idf * tf / (k1 * lengthNorm + tf)
}

fun dcg(gains: List<Int>, k: Int): Double =
    gains.take(k).withIndex().sumOf { (i, g) -> g / (ln(i + 2.0) / ln(2.0)) }   // rank i + 1 -> log2(i + 2)

fun ndcg(gains: List<Int>, allJudged: List<Int>, k: Int): Double {
    val ideal = dcg(allJudged.sortedDescending(), k)
    return if (ideal == 0.0) 0.0 else dcg(gains, k) / ideal
}
