import java.io.File
import kotlin.math.ln

// DCG with graded gains (2 = the fable asked for, 1 = partly relevant) and a log2 discount.
fun dcg(gains: List<Int>) = gains.withIndex().sumOf { (i, g) -> g / (ln(i + 2.0) / ln(2.0)) }

fun ndcg(ranked: List<String>, judged: Map<String, Int>, k: Int): Double {
    val ideal = dcg(judged.values.sortedDescending().take(k))
    return if (ideal == 0.0) 0.0 else dcg(ranked.take(k).map { judged[it] ?: 0 }) / ideal
}

fun precision(ranked: List<String>, judged: Map<String, Int>, k: Int) =
    ranked.take(k).count { (judged[it] ?: 0) > 0 }.toDouble() / k

fun main(args: Array<String>) {
    val corpus = File(args.firstOrNull() ?: "../../projects/m2/corpus")
    val queries = File("data/queries.txt").readLines().filter { it.isNotBlank() }.map { it.split("\t") }
    val qrels = File("data/qrels.txt").readLines().filter { it.isNotBlank() }.map { it.split(" ") }
        .groupBy({ it[0] }, { it[1] to it[2].toInt() }).mapValues { it.value.toMap() }
    val stemmed = Index.load(corpus)
    val raw = Index.load(corpus, stem = false)
    val runs = listOf(
        Triple("tf-idf (M2)", stemmed, TF_IDF),
        Triple("BM25", stemmed, bm25()),
        Triple("BM25, b=0", stemmed, bm25(b = 0.0)),
        Triple("BM25, no stem", raw, bm25()),
    )
    println("%-14s %5s %5s %8s   rank of the best fable, q1..q10".format("run", "P@1", "P@5", "nDCG@10"))
    for ((name, ix, scorer) in runs) {
        var p1 = 0.0; var p5 = 0.0; var nd = 0.0
        val ranks = ArrayList<String>()
        for ((id, text) in queries) {
            val ranked = search(ix, text, scorer, 10).map { ix.names[it.doc] }
            val judged = qrels.getValue(id)
            p1 += precision(ranked, judged, 1); p5 += precision(ranked, judged, 5); nd += ndcg(ranked, judged, 10)
            val best = judged.maxBy { it.value }.key
            ranks += (ranked.indexOf(best) + 1).let { if (it == 0) "-" else "$it" }
        }
        val n = queries.size
        println("%-14s %5.2f %5.2f %8.3f   %s".format(java.util.Locale.ROOT, name, p1 / n, p5 / n, nd / n, ranks.joinToString(" ")))
    }
}
