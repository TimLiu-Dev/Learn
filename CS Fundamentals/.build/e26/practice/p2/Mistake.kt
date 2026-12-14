// Deduplicates by value: a retry is dropped, but so is a second, genuine "+1".
class IdempotentLog {
    val records = mutableListOf<String>()
    private val seen = HashSet<String>()

    fun append(producerId: Long, seq: Int, value: String): String {
        if (!seen.add(value)) return "DUPLICATE"
        records += value
        return "OK"
    }
}
