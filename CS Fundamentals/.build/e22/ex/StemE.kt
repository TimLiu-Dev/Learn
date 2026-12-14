import java.io.File
// Exercise check (Part 1): the tiny stemmer plus Porter's "*o" idea: after -ing/-ed, a short
// consonant-vowel-consonant stem gets its e back (hoping -> hop -> hope).
fun stemE(w: String): String {
    val s = Analyzer.stem(w)
    val stripped = (w.endsWith("ing") || w.endsWith("ed")) && s.length < w.length - 1
    val doubled = Regex("(.)\\1(ing|ed)$").containsMatchIn(w) && w.dropLast(if (w.endsWith("ing")) 3 else 2).let { it.last() !in "lsz" }
    return if (stripped && !doubled && Regex("^[^aeiou]*[aeiou][^aeiouwxy]$").matches(s)) s + "e" else s
}
fun main() {
    val words = File("../data/porter_voc.txt").readLines(); val porter = File("../data/porter_output.txt").readLines()
    fun pairs(keys: List<String>) = keys.groupingBy { it }.eachCount().values.sumOf { it.toLong() * (it - 1) / 2 }
    for ((name, f) in listOf("tiny" to Analyzer::stem, "tiny+e" to ::stemE)) {
        val t = words.map(f)
        val both = pairs(words.indices.map { porter[it] + "|" + t[it] })
        println("%-7s joins %d pairs, %d shared with porter (%.1f%%), %d porter doesn't".format(java.util.Locale.ROOT, name, pairs(t), both, 100.0 * both / pairs(porter), pairs(t) - both))
    }
    println(listOf("hoping", "hoped", "hopping", "rated", "batted", "jumped", "cooked", "fished", "opened", "riding", "coming", "having").joinToString(" ") { "$it>${stemE(it)}" })
}
