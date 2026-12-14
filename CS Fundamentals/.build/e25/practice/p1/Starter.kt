data class PNCounter(val p: Map<String, Long> = emptyMap(), val n: Map<String, Long> = emptyMap()) {
    fun increment(replica: String): PNCounter = TODO("raise this replica's entry in p by 1")
    fun decrement(replica: String): PNCounter = TODO("raise this replica's entry in n by 1")
    fun value(): Long = TODO("sum of p minus sum of n")
    fun merge(o: PNCounter): PNCounter = TODO("entry-wise max of p, and of n")
}
