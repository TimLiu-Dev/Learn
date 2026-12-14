import java.io.*
import java.util.Locale
import kotlin.math.ln

// fables index <corpusDir> <indexFile>   build a compressed positional index on disk
// fables search <indexFile> <query>      BM25 over the words; "quoted phrases" must match exactly
// fables eval <indexFile> <queries> <qrels>
fun DataOutputStream.vint(value: Int) { var v = value; while (v and 0x7F.inv() != 0) { write((v and 0x7F) or 0x80); v = v ushr 7 }; write(v) }
fun DataInputStream.vint(): Int { var s = 0; var r = 0; while (true) { val b = readUnsignedByte(); r = r or ((b and 0x7F) shl s); if (b < 0x80) return r; s += 7 } }

class Posting(val doc: Int, val positions: IntArray)

class DiskIndex(val names: List<String>, val lengths: IntArray, private val blocks: Map<String, ByteArray>) {
    val avgLength = lengths.average()
    fun df(term: String) = blocks[term]?.let { DataInputStream(ByteArrayInputStream(it)).vint() } ?: 0

    // Postings stay compressed in memory until a query asks for that term.
    fun postings(term: String): List<Posting> {
        val input = DataInputStream(ByteArrayInputStream(blocks[term] ?: return emptyList()))
        var doc = 0
        return List(input.vint()) {
            doc += input.vint()
            var p = 0
            Posting(doc, IntArray(input.vint()) { p += input.vint(); p })
        }
    }

    companion object {
        fun build(corpus: File, out: File) {
            val files = corpus.listFiles()!!.filter { it.name.endsWith(".txt") }.sortedBy { it.name }
            val index = java.util.TreeMap<String, MutableList<Pair<Int, MutableList<Int>>>>()
            val lengths = IntArray(files.size)
            files.forEachIndexed { doc, f ->
                val tokens = Analyzer.analyze(f.readText())
                lengths[doc] = tokens.size
                for ((term, pos) in tokens) {
                    val list = index.getOrPut(term) { mutableListOf() }
                    if (list.lastOrNull()?.first != doc) list += doc to mutableListOf()
                    list.last().second += pos
                }
            }
            DataOutputStream(BufferedOutputStream(FileOutputStream(out))).use { o ->
                o.writeInt(0x46424C31)                                        // "FBL1": refuse foreign files
                o.vint(files.size)
                files.forEachIndexed { doc, f -> o.writeUTF(f.name.removeSuffix(".txt")); o.vint(lengths[doc]) }
                o.vint(index.size)
                for ((term, list) in index) {
                    val block = ByteArrayOutputStream()
                    DataOutputStream(block).run {
                        vint(list.size); var last = 0
                        for ((doc, positions) in list) {
                            vint(doc - last); last = doc; vint(positions.size)
                            var lp = 0; for (p in positions) { vint(p - lp); lp = p }
                        }
                    }
                    o.writeUTF(term); o.vint(block.size()); block.writeTo(o)
                }
            }
            println("indexed ${files.size} fables, ${index.size} terms -> ${out.length()} bytes")
        }

        fun open(file: File): DiskIndex = DataInputStream(BufferedInputStream(FileInputStream(file))).use { i ->
            check(i.readInt() == 0x46424C31) { "$file is not a fables index" }
            val n = i.vint()
            val names = ArrayList<String>(); val lengths = IntArray(n)
            repeat(n) { names += i.readUTF(); lengths[it] = i.vint() }
            val blocks = HashMap<String, ByteArray>()
            repeat(i.vint()) { val term = i.readUTF(); blocks[term] = ByteArray(i.vint()).also(i::readFully) }
            DiskIndex(names, lengths, blocks)
        }
    }
}

// Phrase check over the decoded positions of one document.
fun hasPhrase(tokens: List<Analyzer.Token>, positions: List<IntArray>): Boolean =
    positions[0].any { p -> tokens.indices.all { i -> (p + tokens[i].pos - tokens[0].pos) in positions[i] } }

fun search(ix: DiskIndex, query: String, k: Int = 5, k1: Double = 1.2, b: Double = 0.75): List<Pair<Int, Double>> {
    val phrases = Regex("\"([^\"]+)\"").findAll(query).map { Analyzer.analyze(it.groupValues[1]) }.filter { it.isNotEmpty() }.toList()
    val scores = HashMap<Int, Double>()
    for (term in Analyzer.terms(query.replace("\"", " ")).distinct()) {
        val list = ix.postings(term)
        val idf = ln(1 + (ix.names.size - list.size + 0.5) / (list.size + 0.5))
        for (p in list) {
            val tf = p.positions.size
            scores.merge(p.doc, idf * tf / (k1 * ((1 - b) + b * ix.lengths[p.doc] / ix.avgLength) + tf), Double::plus)
        }
    }
    for (tokens in phrases) {                                             // a phrase is a filter on top
        val byTerm = tokens.map { t -> ix.postings(t.term).associate { it.doc to it.positions } }
        scores.keys.retainAll { doc -> byTerm.all { doc in it } && hasPhrase(tokens, byTerm.map { it.getValue(doc) }) }
    }
    return scores.toList().sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first }).take(k)
}

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        "index" -> DiskIndex.build(File(args[1]), File(args[2]))
        "search" -> {
            val ix = DiskIndex.open(File(args[1]))
            val hits = search(ix, args.drop(2).joinToString(" "))
            if (hits.isEmpty()) println("no matches")
            hits.forEach { (doc, s) -> println("%7.3f  %s".format(Locale.ROOT, s, ix.names[doc])) }
        }
        "eval" -> {
            val ix = DiskIndex.open(File(args[1]))
            val qrels = File(args[3]).readLines().filter { it.isNotBlank() }.map { it.split(" ") }
                .groupBy({ it[0] }, { it[1] to it[2].toInt() }).mapValues { it.value.toMap() }
            var p1 = 0.0; var p5 = 0.0; var nd = 0.0; var n = 0
            fun dcg(g: List<Int>) = g.withIndex().sumOf { (i, x) -> x / (ln(i + 2.0) / ln(2.0)) }
            for (line in File(args[2]).readLines().filter { it.isNotBlank() }) {
                val (id, text) = line.split("\t")
                val judged = qrels.getValue(id)
                val ranked = search(ix, text, 10).map { ix.names[it.first] }
                val gains = ranked.map { judged[it] ?: 0 }
                p1 += gains.take(1).count { it > 0 }; p5 += gains.take(5).count { it > 0 } / 5.0
                nd += dcg(gains) / dcg(judged.values.sortedDescending().take(10)); n++
                val best = ranked.indexOf(judged.maxBy { it.value }.key)
                println("%-4s best at %-2s %s".format(id, if (best < 0) "-" else "${best + 1}", text))
            }
            println("BM25 from disk: P@1 %.2f  P@5 %.2f  nDCG@10 %.3f over %d queries".format(Locale.ROOT, p1 / n, p5 / n, nd / n, n))
        }
        else -> { System.err.println("usage: fables index <corpus> <file> | search <file> <query> | eval <file> <queries> <qrels>"); kotlin.system.exitProcess(2) }
    }
}
