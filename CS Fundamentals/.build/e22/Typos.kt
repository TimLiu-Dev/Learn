import java.io.File

// Character trigrams of a word, padded so the first and last letters count too: "lion" -> $li lio ion on$
fun trigrams(w: String): Set<String> = "$$w$".windowed(3).toSet()

// Levenshtein distance by dynamic programming (L21), one row at a time.
fun editDistance(a: String, b: String): Int {
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1).also { it[0] = i }
        for (j in 1..b.length) {
            val sub = prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
            cur[j] = minOf(sub, prev[j] + 1, cur[j - 1] + 1)
        }
        prev = cur
    }
    return prev[b.length]
}

fun main(args: Array<String>) {
    val dir = File(args.firstOrNull() ?: "../../projects/m2/corpus")
    val vocab = dir.listFiles()!!.sorted().flatMap { Analyzer.terms(it.readText(), stem = false) }
        .groupingBy { it }.eachCount()                                 // word -> how often it occurs
    val gramIndex = HashMap<String, MutableList<String>>()             // trigram -> words containing it
    for (w in vocab.keys.sorted()) for (g in trigrams(w)) gramIndex.getOrPut(g) { mutableListOf() } += w
    println("${vocab.size} distinct words, ${gramIndex.size} distinct trigrams")

    for (typo in listOf("tortise", "grashopper", "lyon", "wolfe", "shephard")) {
        val grams = trigrams(typo)
        val shared = HashMap<String, Int>()                            // candidate -> trigrams in common
        for (g in grams) for (w in gramIndex[g].orEmpty()) shared.merge(w, 1, Int::plus)
        val best = shared.entries
            .map { (w, n) -> Triple(w, n.toDouble() / (grams.size + trigrams(w).size - n), editDistance(typo, w)) }
            .filter { it.second >= 0.2 && it.third <= 2 }              // Jaccard first (cheap), then edits
            .sortedWith(compareBy<Triple<String, Double, Int>> { it.third }.thenByDescending { vocab[it.first] })
            .take(3)
        println("%-10s %d candidates share a trigram -> %s".format(typo, shared.size,
            best.joinToString { "%s (jaccard %.2f, %d edits, x%d)".format(java.util.Locale.ROOT, it.first, it.second, it.third, vocab[it.first]) }))
    }
}
