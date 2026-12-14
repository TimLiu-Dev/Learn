import java.text.Normalizer
import java.util.Locale

val STOP = setOf("a", "an", "and", "in", "is", "it", "of", "the", "to")

fun normalize(text: String): String =
    TODO("NFKC, lowercase(Locale.ROOT), then NFD and remove \\p{M}")

fun stem(word: String): String =
    TODO("the four rules from the task, in order")

fun analyze(text: String): List<String> =
    TODO("normalize, split on [^\\p{L}\\p{N}]+, drop empties and STOP, stem")
