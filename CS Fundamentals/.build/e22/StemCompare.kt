import java.io.File

// Porter's own test files: 23,531 words and the stem his reference C code gives each one.
fun main(args: Array<String>) {
    val dir = args.firstOrNull() ?: "data"
    val words = File("$dir/porter_voc.txt").readLines()
    val porter = File("$dir/porter_output.txt").readLines()
    val tiny = words.map(Analyzer::stem)

    // Two words are "conflated" when a stemmer gives them the same stem. Count such pairs.
    fun pairs(keys: List<String>) = keys.groupingBy { it }.eachCount().values.sumOf { it.toLong() * (it - 1) / 2 }
    val both = pairs(words.indices.map { porter[it] + "|" + tiny[it] })
    println("words %d   distinct stems: porter %d, tiny %d".format(words.size, porter.toSet().size, tiny.toSet().size))
    println("pairs joined: porter %d, tiny %d, both %d".format(pairs(porter), pairs(tiny), both))
    println("tiny joins %.1f%% of porter's pairs".format(java.util.Locale.ROOT, 100.0 * both / pairs(porter)))

    val stemOf = words.indices.associate { words[it] to (tiny[it] to porter[it]) }
    for (w in listOf("hope", "hopes", "hoping", "hop", "running", "ran", "speed", "news",
                     "happiness", "happily", "general", "generous", "university", "universe")) {
        val (t, p) = stemOf.getValue(w)
        println("%-12s tiny %-11s porter %s".format(w, t, p))
    }
}
