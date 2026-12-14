import java.io.File
import kotlin.math.ln

// An in-memory index with what ranking needs: term frequencies and document lengths.
class Index(val names: List<String>, texts: List<String>, stem: Boolean = true) {
    val stem = stem
    val postings = HashMap<String, MutableList<IntArray>>()   // term -> [docId, tf] pairs, ascending docId
    val lengths = IntArray(texts.size)                        // terms kept per document (stop words don't count)
    val avgLength: Double
    init {
        texts.forEachIndexed { doc, text ->
            val terms = Analyzer.terms(text, stem)
            lengths[doc] = terms.size
            for ((term, tf) in terms.groupingBy { it }.eachCount()) postings.getOrPut(term) { mutableListOf() } += intArrayOf(doc, tf)
        }
        avgLength = lengths.average()
    }
    val size get() = names.size
    fun df(term: String) = postings[term]?.size ?: 0

    companion object {
        fun load(dir: File, stem: Boolean = true): Index {
            val files = dir.listFiles()!!.filter { it.name.endsWith(".txt") }.sortedBy { it.name }
            return Index(files.map { it.name.removeSuffix(".txt") }, files.map { it.readText() }, stem)
        }
    }
}

// Each scorer answers: how much does one occurrence count of `term` add for this document?
fun interface Scorer { fun score(ix: Index, term: String, tf: Int, doc: Int): Double }

// M2's tf-idf: raw tf times smoothed idf. No notion of document length.
val TF_IDF = Scorer { ix, term, tf, _ -> tf * (ln((ix.size + 1.0) / (ix.df(term) + 1.0)) + 1) }

// BM25, Robertson & Zaragoza (2009) eq. 3.15, with Lucene's idf (never negative).
fun bm25(k1: Double = 1.2, b: Double = 0.75) = Scorer { ix, term, tf, doc ->
    val n = ix.df(term).toDouble()
    val idf = ln(1 + (ix.size - n + 0.5) / (n + 0.5))
    val lengthNorm = (1 - b) + b * ix.lengths[doc] / ix.avgLength       // B in eq. 3.12
    idf * tf / (k1 * lengthNorm + tf)                                  // saturates: never above idf
}

data class Hit(val doc: Int, val score: Double)

// OR query: every document with at least one query term, summed over the (distinct) query terms.
fun search(ix: Index, query: String, scorer: Scorer, k: Int = 10): List<Hit> {
    val scores = HashMap<Int, Double>()
    for (term in Analyzer.terms(query, ix.stem).distinct())
        for ((doc, tf) in ix.postings[term].orEmpty()) scores.merge(doc, scorer.score(ix, term, tf, doc), Double::plus)
    return scores.map { (d, s) -> Hit(d, s) }
        .sortedWith(compareByDescending<Hit> { it.score }.thenBy { it.doc }).take(k)
}
