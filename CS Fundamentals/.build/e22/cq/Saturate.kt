import java.util.Locale

fun main() {
    val k1 = 1.2
    // BM25's tf part in an average-length document: tf / (k1 + tf)
    println(listOf(1, 3, 100).joinToString(" ") { tf -> "%.2f".format(Locale.ROOT, tf / (k1 + tf)) })
}
