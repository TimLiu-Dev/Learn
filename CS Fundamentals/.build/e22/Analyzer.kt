import java.text.Normalizer
import java.util.Locale

// One analyzer for documents AND queries: if the two disagree, nothing matches.
object Analyzer {
    // Lucene EnglishAnalyzer's default stop set: 33 words.
    val STOP = setOf(
        "a", "an", "and", "are", "as", "at", "be", "but", "by", "for", "if", "in", "into", "is",
        "it", "no", "not", "of", "on", "or", "such", "that", "the", "their", "then", "there",
        "these", "they", "this", "to", "was", "will", "with",
    )
    private val MARKS = Regex("\\p{M}+")
    private val SPLIT = Regex("[^\\p{L}\\p{N}']+")

    // A term and where it stood. Stop words are dropped, but they still use up a position.
    data class Token(val term: String, val pos: Int)

    fun normalize(text: String): String {
        val compat = Normalizer.normalize(text, Normalizer.Form.NFKC)     // ﬁ -> fi, Ｆ -> F
        val lower = compat.lowercase(Locale.ROOT).replace('’', '\'')     // never the default locale (L2)
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replace(MARKS, "")   // é -> e + accent -> e
    }

    fun analyze(text: String, stem: Boolean = true): List<Token> {
        val out = ArrayList<Token>()
        var pos = 0
        for (raw in normalize(text).split(SPLIT)) {
            val word = raw.trim('\'').removeSuffix("'s").replace("'", "")   // fox's -> fox, don't -> dont
            if (word.isEmpty()) continue
            if (word !in STOP) out += Token(if (stem) stem(word) else word, pos)
            pos++
        }
        return out
    }

    fun terms(text: String, stem: Boolean = true): List<String> = analyze(text, stem).map { it.term }

    // A tiny suffix stripper: plurals, then -ing / -ed. Eight rules; Porter's has dozens, in five steps.
    fun stem(w: String): String {
        if (w.length <= 3) return w
        var s = when {
            w.endsWith("sses") -> w.dropLast(2)                        // glasses -> glass
            w.endsWith("ies") && w.length > 4 -> w.dropLast(3) + "y"  // berries -> berry
            w.endsWith("xes") || w.endsWith("ches") || w.endsWith("shes") -> w.dropLast(2)   // foxes -> fox
            w.endsWith("ss") || w.endsWith("us") || w.endsWith("is") -> w
            w.endsWith("s") -> w.dropLast(1)                           // lions -> lion
            else -> w
        }
        for (suffix in listOf("ing", "ed")) {
            if (!s.endsWith(suffix)) continue
            val rest = s.dropLast(suffix.length)
            if (rest.length >= 3 && rest.any { it in "aeiouy" }) {
                val doubled = rest[rest.length - 1] == rest[rest.length - 2] && rest.last() !in "lsz"
                s = if (doubled) rest.dropLast(1) else rest                // running -> runn -> run
            }
            break
        }
        return s
    }
}
