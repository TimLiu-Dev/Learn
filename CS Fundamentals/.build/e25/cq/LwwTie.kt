data class Write(val value: String, val time: Long)

fun main() {
    val a = Write("2 L", 7)
    val b = Write("1 L", 7)
    val onA = maxOf(a, b, compareBy { it.time })     // A merges B's write into its own
    val onB = maxOf(b, a, compareBy { it.time })     // B merges A's write into its own
    println("${onA.value} | ${onB.value}")
}
