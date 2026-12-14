import kotlin.math.ceil
import kotlin.math.log2

// Bits per character: H = -sum of p * log2(p) over the distinct characters.
fun entropy(text: String): Double {
    if (text.isEmpty()) return 0.0
    val counts = text.groupingBy { it }.eachCount()
    return counts.values.sumOf { c ->
        val p = c.toDouble() / text.length
        -p * log2(p)
    }
}

// The order-0 bound in whole bytes: ceil(H * n / 8).
fun orderZeroBytes(text: String): Int = ceil(entropy(text) * text.length / 8).toInt()
