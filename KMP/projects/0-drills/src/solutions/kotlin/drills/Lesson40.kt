package drills

class ByteBudgetCache(private val maxBytes: Int) {
    // LinkedHashMap keeps insertion order. Removing and re-adding on use makes it least-recently-used order.
    private val entries = LinkedHashMap<String, ByteArray>()
    var sizeInBytes = 0
        private set

    fun put(key: String, value: ByteArray) {
        entries.remove(key)?.let { sizeInBytes -= it.size }
        if (value.size > maxBytes) return
        entries[key] = value
        sizeInBytes += value.size
        while (sizeInBytes > maxBytes) {
            val oldest = entries.keys.first()
            sizeInBytes -= entries.remove(oldest)!!.size
        }
    }

    fun get(key: String): ByteArray? {
        val value = entries.remove(key) ?: return null
        entries[key] = value
        return value
    }
}
