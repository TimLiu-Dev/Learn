import java.io.File
import java.util.Locale
// Exercise check (Part 2): nDCG@10 over the 10 judged queries for a grid of k1 and b.
fun main() {
    val ix = Index.load(File("../../../projects/m2/corpus"))
    val queries = File("../data/queries.txt").readLines().filter { it.isNotBlank() }.map { it.split("\t") }
    val qrels = File("../data/qrels.txt").readLines().filter { it.isNotBlank() }.map { it.split(" ") }
        .groupBy({ it[0] }, { it[1] to it[2].toInt() }).mapValues { it.value.toMap() }
    fun dcg(g: List<Int>) = g.withIndex().sumOf { (i, x) -> x / (Math.log(i + 2.0) / Math.log(2.0)) }
    val bs = listOf(0.0, 0.25, 0.5, 0.75, 1.0)
    println("k1 \\ b " + bs.joinToString(" ") { "%6.2f".format(Locale.ROOT, it) })
    for (k1 in listOf(0.6, 0.9, 1.2, 1.5, 2.0)) {
        println("%6.1f ".format(Locale.ROOT, k1) + bs.joinToString(" ") { b ->
            val nd = queries.sumOf { (id, text) ->
                val judged = qrels.getValue(id)
                val gains = search(ix, text, bm25(k1, b), 10).map { judged[ix.names[it.doc]] ?: 0 }
                dcg(gains) / dcg(judged.values.sortedDescending())
            } / queries.size
            "%6.3f".format(Locale.ROOT, nd)
        })
    }
}
