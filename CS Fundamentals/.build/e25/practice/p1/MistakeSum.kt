data class PNCounter(val p: Map<String, Long> = emptyMap(), val n: Map<String, Long> = emptyMap()) {
    // Merge adds the entries instead of taking the maximum.
    fun increment(replica: String) = copy(p = p + (replica to (p[replica] ?: 0L) + 1))
    fun decrement(replica: String) = copy(n = n + (replica to (n[replica] ?: 0L) + 1))
    fun value() = p.values.sum() - n.values.sum()
    fun merge(o: PNCounter) = PNCounter(sumMerge(p, o.p), sumMerge(n, o.n))
}

private fun sumMerge(a: Map<String, Long>, b: Map<String, Long>) =
    (a.keys + b.keys).associateWith { (a[it] ?: 0L) + (b[it] ?: 0L) }
