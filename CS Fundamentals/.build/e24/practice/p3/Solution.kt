data class Entry(val term: Int, val cmd: String)

fun logsMatch(a: List<Entry>, b: List<Entry>): Boolean {
    var i = minOf(a.size, b.size)
    while (i > 0 && a[i - 1].term != b[i - 1].term) i--       // the highest index with the same term in both
    return a.subList(0, i) == b.subList(0, i)                 // the logs must agree all the way up to it
}

fun firstUnsafeIndex(applied: List<List<String>>): Int? {
    val longest = applied.maxOfOrNull { it.size } ?: 0
    for (i in 1..longest) {
        if (applied.filter { it.size >= i }.map { it[i - 1] }.toSet().size > 1) return i
    }
    return null
}
