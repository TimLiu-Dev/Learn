import java.util.Locale

fun main() {
    val amp = DoubleArray(4) { 0.5 }                // N = 4, all equal
    val seen = mutableListOf<String>()
    repeat(2) {
        amp[2] = -amp[2]                            // oracle: mark item 2
        val mean = amp.average()
        for (i in amp.indices) amp[i] = 2 * mean - amp[i]
        seen += String.format(Locale.ROOT, "%.2f", amp[2] * amp[2])
    }
    println(seen.joinToString(" "))
}
