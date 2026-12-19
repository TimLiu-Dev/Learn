class Cache(sizeBytes: Int, val blockBytes: Int, val ways: Int) {
    val sets = sizeBytes / (blockBytes * ways)
    val lines = List(sets) { ArrayDeque<Long>() }          // per set: tags, most recently used first
    var hits = 0; var misses = 0

    fun access(address: Long): Boolean {
        TODO("split the address, then look for the tag in its set; keep the set in LRU order")
    }
}
