data class PNCounter(val p: Map<String, Long> = emptyMap(), val n: Map<String, Long> = emptyMap()) {
    // One map for both directions: a decrement lowers this replica's entry, and merge takes the max.
    fun increment(replica: String) = copy(p = p + (replica to (p[replica] ?: 0L) + 1))
    fun decrement(replica: String) = copy(p = p + (replica to (p[replica] ?: 0L) - 1))
    fun value() = p.values.sum()
    fun merge(o: PNCounter) = PNCounter(maxMerge(p, o.p), emptyMap())
}

private fun maxMerge(a: Map<String, Long>, b: Map<String, Long>) =
    (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0L, b[it] ?: 0L) }
