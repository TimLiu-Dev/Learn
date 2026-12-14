import java.util.Locale
import kotlin.math.sqrt

// cos(a, b) = a.b / (|a| |b|): 1 means same direction, 0 unrelated, -1 opposite.
fun cosine(a: DoubleArray, b: DoubleArray): Double {
    var dot = 0.0; var na = 0.0; var nb = 0.0
    for (i in a.indices) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
    return dot / (sqrt(na) * sqrt(nb))
}

fun main() {
    // Hand-made 3-D toy vectors. Real embeddings are learned, have hundreds or thousands of
    // dimensions, and no dimension has a human meaning like "royalty".
    val words = linkedMapOf(
        "king" to doubleArrayOf(0.9, 0.5, 0.7),
        "queen" to doubleArrayOf(0.7, 0.35, 0.9),
        "man" to doubleArrayOf(0.3, 0.5, 0.1),
        "woman" to doubleArrayOf(0.3, 0.4, 0.12),
        "prince" to doubleArrayOf(0.8, 0.6, 0.5),
        "apple" to doubleArrayOf(0.1, 0.2, 0.9),
    )
    fun sim(a: String, b: String) = String.format(Locale.ROOT, "%.3f", cosine(words.getValue(a), words.getValue(b)))
    println("cos(king, queen)=${sim("king", "queen")}  cos(king, apple)=${sim("king", "apple")}  cos(man, woman)=${sim("man", "woman")}")

    // king - man + woman
    val target = DoubleArray(3) { words.getValue("king")[it] - words.getValue("man")[it] + words.getValue("woman")[it] }
    val ranked = words.keys.sortedByDescending { cosine(words.getValue(it), target) }
    println("nearest to king - man + woman: " + ranked.joinToString { String.format(Locale.ROOT, "%s %.3f", it, cosine(words.getValue(it), target)) })
    println("best, inputs allowed:  ${ranked.first()}")
    println("best, inputs excluded: ${ranked.first { it !in setOf("king", "man", "woman") }}")
}
