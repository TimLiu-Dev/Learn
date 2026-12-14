import java.io.File
import java.util.Locale

fun main(args: Array<String>) {
    val ix = Index.load(File(args.firstOrNull() ?: "../../projects/m2/corpus"))
    println("%d fables, average length %.1f terms, df(dog) = %d".format(Locale.ROOT, ix.size, ix.avgLength, ix.df("dog")))

    // One term's contribution as tf grows, in a short, an average and a long document.
    val bm = bm25()
    fun weight(s: Scorer, tf: Int, length: Int): Double {
        val saved = ix.lengths[0]; ix.lengths[0] = length                // pretend doc 0 has this length
        return s.score(ix, "dog", tf, 0).also { ix.lengths[0] = saved }
    }
    val avg = ix.avgLength.toInt()
    println("tf   tf-idf   BM25 short(%d) avg(%d) long(%d)".format(avg / 2, avg, avg * 2))
    for (tf in listOf(1, 2, 4, 8, 16)) println("%2d %8.2f %11.2f %8.2f %8.2f".format(Locale.ROOT, tf,
        weight(TF_IDF, tf, avg), weight(bm, tf, avg / 2), weight(bm, tf, avg), weight(bm, tf, avg * 2)))

    val query = "dog drops his meat chasing its reflection"
    val terms = Analyzer.terms(query)
    println("query terms: $terms")
    for ((name, s) in listOf("tf-idf" to TF_IDF, "BM25" to bm)) {
        println(name)
        for (h in search(ix, query, s, 5)) {
            val tfs = terms.joinToString(" ") { t -> "$t=" + (ix.postings[t]?.firstOrNull { it[0] == h.doc }?.get(1) ?: 0) }
            println("  %6.2f  %-32s len %3d  %s".format(Locale.ROOT, h.score, ix.names[h.doc], ix.lengths[h.doc], tfs))
        }
    }
}
