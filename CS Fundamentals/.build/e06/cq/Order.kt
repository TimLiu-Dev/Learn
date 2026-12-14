import kotlin.math.log2

fun entropy(s: String): Double =
    s.groupingBy { it }.eachCount().values.sumOf { c ->
        val p = c.toDouble() / s.length
        -p * log2(p)
    }

fun main() {
    println("${entropy("aabbccdd")} ${entropy("abcdabcd")}")
}
