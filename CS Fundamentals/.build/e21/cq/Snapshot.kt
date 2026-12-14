data class V(val value: Int, val begin: Long, val end: Long)      // visible during [begin, end)

fun main() {
    val chain = listOf(V(100, 1, 4), V(150, 4, 7), V(180, 7, Long.MAX_VALUE))
    fun read(snapshot: Long) = chain.first { it.begin <= snapshot && snapshot < it.end }.value
    println("${read(3)} ${read(4)} ${read(7)}")
}
