import java.io.File

// A positional index: term -> doc -> the positions where the term occurs.
class PositionalIndex(val names: List<String>, texts: List<String>) {
    val postings = HashMap<String, java.util.TreeMap<Int, MutableList<Int>>>()
    init {
        texts.forEachIndexed { doc, text ->
            for ((term, pos) in Analyzer.analyze(text)) postings.getOrPut(term) { java.util.TreeMap() }.getOrPut(doc) { mutableListOf() } += pos
        }
    }

    // Phrase: every term at its own offset from the first. Stop words keep their slots, so
    // "the lion and the mouse" means lion at p and mouse at p + 3.
    fun phrase(query: String): List<Int> {
        val tokens = Analyzer.analyze(query)
        if (tokens.isEmpty()) return emptyList()
        val lists = tokens.map { postings[it.term] ?: return emptyList() }
        val docs = lists.map { it.keys as Set<Int> }.reduce { a, b -> a.intersect(b) }.sorted()   // AND first: cheap
        return docs.filter { doc ->
            val first = lists[0].getValue(doc)
            first.any { p -> tokens.indices.all { i -> (p + tokens[i].pos - tokens[0].pos) in lists[i].getValue(doc) } }
        }
    }

    // Proximity: two terms, either order, at most `slop` positions apart.
    fun near(a: String, b: String, slop: Int): List<Int> {
        val pa = postings[Analyzer.stem(a)] ?: return emptyList()
        val pb = postings[Analyzer.stem(b)] ?: return emptyList()
        return pa.keys.intersect(pb.keys).sorted().filter { doc ->
            pa.getValue(doc).any { x -> pb.getValue(doc).any { y -> kotlin.math.abs(x - y) <= slop } }
        }
    }
}

fun main(args: Array<String>) {
    val dir = File(args.firstOrNull() ?: "../../projects/m2/corpus")
    val files = dir.listFiles()!!.filter { it.name.endsWith(".txt") }.sortedBy { it.name }
    val ix = PositionalIndex(files.map { it.name.removeSuffix(".txt") }, files.map { it.readText() })
    fun show(label: String, docs: List<Int>) =
        println("%-34s %3d  %s".format(label, docs.size, docs.take(3).joinToString { ix.names[it] }))

    for (q in listOf("sour grapes", "grapes are sour", "young man", "the lion and the mouse")) {
        val and = Analyzer.terms(q).map<String, Set<Int>> { ix.postings[it]?.keys ?: emptySet() }.reduce { a, b -> a.intersect(b) }
        show("AND    $q", and.sorted())
        show("PHRASE \"$q\"", ix.phrase(q))
    }
    show("NEAR   wolf lamb, slop 3", ix.near("wolf", "lamb", 3))
    show("NEAR   wolf lamb, slop 30", ix.near("wolf", "lamb", 30))
}
