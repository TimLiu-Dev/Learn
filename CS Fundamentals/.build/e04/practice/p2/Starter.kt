class Fenwick(private val n: Int) {
    private val t = LongArray(n + 1)                     // t[0] is unused

    fun add(index: Int, delta: Long) {                   // a[index] += delta
        TODO("start at index + 1 and climb while i <= n")
    }

    fun prefixSum(count: Int): Long {                    // a[0] + … + a[count - 1]
        TODO("start at count and descend while i > 0")
    }

    fun rangeSum(from: Int, to: Int) = prefixSum(to) - prefixSum(from)
}
