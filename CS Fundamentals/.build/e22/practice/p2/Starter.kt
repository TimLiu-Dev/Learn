import kotlin.math.ln

fun bm25(tf: Int, df: Int, docs: Int, length: Int, avgLength: Double, k1: Double = 1.2, b: Double = 0.75): Double =
    TODO("idf × tf / (k1 × B + tf)")

fun ndcg(gains: List<Int>, allJudged: List<Int>, k: Int): Double =
    TODO("DCG@k of gains / DCG@k of allJudged sorted descending")
