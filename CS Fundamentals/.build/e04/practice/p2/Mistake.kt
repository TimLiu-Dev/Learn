class Fenwick(private val n: Int) {
    private val t = LongArray(n + 1)

    fun add(index: Int, delta: Long) {
        var i = index + 1
        while (i <= n) { t[i] += delta; i += i and -i }
    }

    fun prefixSum(count: Int): Long {                    // Mistake: steps down by 1, re-adding overlapping ranges
        var i = count
        var s = 0L
        while (i > 0) { s += t[i]; i -= 1 }
        return s
    }

    fun rangeSum(from: Int, to: Int) = prefixSum(to) - prefixSum(from)
}
