const val INF = Long.MAX_VALUE

data class Version(val value: Int, val begin: Long, var end: Long = INF)    // visible during [begin, end)

fun visible(v: Version, snapshot: Long): Boolean = v.begin <= snapshot && snapshot < v.end

fun read(chain: List<Version>, snapshot: Long): Int? = chain.firstOrNull { visible(it, snapshot) }?.value

fun install(chain: MutableList<Version>, value: Int, commitTs: Long, start: Long): Boolean {
    val newest = chain.last()
    if (newest.begin > start) return false          // someone committed this key after my snapshot
    newest.end = commitTs                            // the old version stops being current...
    chain += Version(value, commitTs)                // ...exactly when the new one starts
    return true
}

fun vacuum(chain: MutableList<Version>, horizon: Long): Int {
    val before = chain.size
    chain.removeAll { it.end <= horizon }            // no snapshot at or after horizon can see these
    return before - chain.size
}
