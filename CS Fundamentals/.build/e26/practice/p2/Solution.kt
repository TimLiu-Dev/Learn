class IdempotentLog {
    val records = mutableListOf<String>()
    private val lastSeq = HashMap<Long, Int>()      // producer id -> last sequence number written

    fun append(producerId: Long, seq: Int, value: String): String {
        val last = lastSeq[producerId] ?: -1
        if (seq <= last) return "DUPLICATE"
        check(seq == last + 1) { "producer $producerId sent $seq, expected ${last + 1}" }
        lastSeq[producerId] = seq
        records += value
        return "OK"
    }
}
