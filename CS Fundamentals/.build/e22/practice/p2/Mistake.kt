import kotlin.math.ln

// Forgets document length: B is always 1, as if b were 0.
fun bm25(tf: Int, df: Int, docs: Int, length: Int, avgLength: Double, k1: Double = 1.2, b: Double = 0.75): Double {
    val idf = ln(1 + (docs - df + 0.5) / (df + 0.5))
    return idf * tf / (k1 + tf)
}

fun dcg(gains: List<Int>, k: Int): Double =
    gains.take(k).withIndex().sumOf { (i, g) -> g / (ln(i + 2.0) / ln(2.0)) }

fun ndcg(gains: List<Int>, allJudged: List<Int>, k: Int): Double {
    val ideal = dcg(allJudged.sortedDescending(), k)
    return if (ideal == 0.0) 0.0 else dcg(gains, k) / ideal
}
