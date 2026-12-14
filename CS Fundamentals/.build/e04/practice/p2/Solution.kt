class Fenwick(private val n: Int) {
    private val t = LongArray(n + 1)                     // t[0] is unused

    fun add(index: Int, delta: Long) {                   // a[index] += delta
        var i = index + 1
        while (i <= n) { t[i] += delta; i += i and -i }  // every node whose range covers i
    }

    fun prefixSum(count: Int): Long {                    // a[0] + … + a[count - 1]
        var i = count
        var s = 0L
        while (i > 0) { s += t[i]; i -= i and -i }       // drop the lowest set bit each step
        return s
    }

    fun rangeSum(from: Int, to: Int) = prefixSum(to) - prefixSum(from)
}
