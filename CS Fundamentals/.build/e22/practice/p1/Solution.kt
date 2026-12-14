import java.text.Normalizer
import java.util.Locale

val STOP = setOf("a", "an", "and", "in", "is", "it", "of", "the", "to")

fun normalize(text: String): String {
    val compat = Normalizer.normalize(text, Normalizer.Form.NFKC)          // ﬁ -> fi, Ｆ -> F
    val lower = compat.lowercase(Locale.ROOT)
    return Normalizer.normalize(lower, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
}

fun stem(word: String): String {
    if (word.length <= 3) return word
    val s = when {
        word.endsWith("ies") && word.length > 4 -> word.dropLast(3) + "y"
        word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }
    val rest = s.removeSuffix("ing")
    return if (rest != s && rest.length >= 3 && rest.any { it in "aeiouy" }) rest else s
}

fun analyze(text: String): List<String> =
    normalize(text).split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() && it !in STOP }
        .map(::stem)
