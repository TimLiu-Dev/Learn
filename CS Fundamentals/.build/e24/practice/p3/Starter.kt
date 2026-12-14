data class Entry(val term: Int, val cmd: String)

fun logsMatch(a: List<Entry>, b: List<Entry>): Boolean =
    TODO("find the highest index where both logs have an entry with the same term; compare the prefixes up to it")

fun firstUnsafeIndex(applied: List<List<String>>): Int? =
    TODO("for each index, collect what every node that got that far applied there")
