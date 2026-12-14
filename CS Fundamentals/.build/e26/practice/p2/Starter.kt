class IdempotentLog {
    val records = mutableListOf<String>()

    fun append(producerId: Long, seq: Int, value: String): String =
        TODO("compare seq with the last sequence number written for this producer")
}
