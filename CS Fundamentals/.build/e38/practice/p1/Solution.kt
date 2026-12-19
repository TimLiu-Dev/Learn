class Cache(sizeBytes: Int, val blockBytes: Int, val ways: Int) {
    val sets = sizeBytes / (blockBytes * ways)
    val lines = List(sets) { ArrayDeque<Long>() }          // per set: tags, most recently used first
    var hits = 0; var misses = 0

    fun access(address: Long): Boolean {
        val block = address / blockBytes
        val set = lines[(block % sets).toInt()]
        val tag = block / sets
        val hit = set.remove(tag)                          // found: take it out, to put it back in front
        if (hit) hits++ else {
            misses++
            if (set.size == ways) set.removeLast()         // evict the least recently used
        }
        set.addFirst(tag)
        return hit
    }
}
