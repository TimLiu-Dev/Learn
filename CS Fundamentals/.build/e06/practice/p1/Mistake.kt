import kotlin.math.ceil
import kotlin.math.ln

// Natural log instead of log2: the answer comes out in "nats", not bits.
fun entropy(text: String): Double {
    if (text.isEmpty()) return 0.0
    val counts = text.groupingBy { it }.eachCount()
    return counts.values.sumOf { c ->
        val p = c.toDouble() / text.length
        -p * ln(p)
    }
}

fun orderZeroBytes(text: String): Int = ceil(entropy(text) * text.length / 8).toInt()
