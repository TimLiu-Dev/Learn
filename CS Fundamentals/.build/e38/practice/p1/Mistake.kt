class Cache(sizeBytes: Int, val blockBytes: Int, val ways: Int) {
    val sets = sizeBytes / (blockBytes * ways)
    val lines = List(sets) { ArrayDeque<Long>() }
    var hits = 0; var misses = 0

    fun access(address: Long): Boolean {                   // FIFO: a hit doesn't refresh the tag
        val block = address / blockBytes
        val set = lines[(block % sets).toInt()]
        val tag = block / sets
        if (tag in set) { hits++; return true }
        misses++
        if (set.size == ways) set.removeLast()
        set.addFirst(tag)
        return false
    }
}
