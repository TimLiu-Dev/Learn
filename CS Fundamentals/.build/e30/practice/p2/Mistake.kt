class HeapError(message: String) : RuntimeException(message)

class Block(val size: Int, var live: Boolean)

class Heap(capacity: Int) {
    val memory = ByteArray(capacity)
    val blocks = sortedMapOf<Int, Block>()   // start address -> block, in address order
    var top = 8                              // next never-used address; 0..7 is the NULL page
        private set

    fun malloc(n: Int): Int {
        val reused = blocks.entries.firstOrNull { !it.value.live && it.value.size >= n }
        if (reused != null) {
            reused.value.live = true            // no splitting: the block keeps its old size
            return reused.key
        }
        if (top + n > memory.size) return 0     // out of memory: NULL
        val p = top
        blocks[p] = Block(n, live = true)
        top += n
        return p
    }

    fun free(p: Int) {
        if (p == 0) return                      // free(NULL) is allowed
        val b = blocks[p] ?: throw HeapError("invalid free")
        if (!b.live) throw HeapError("double free")
        b.live = false
    }

    private fun checked(p: Int, offset: Int): Int {
        val b = blocks[p] ?: throw HeapError("invalid pointer")
        if (!b.live) throw HeapError("use after free")
        if (offset < 0 || offset > b.size) throw HeapError("heap-buffer-overflow")   // Mistake: > lets offset == size through
        return p + offset
    }

    fun store(p: Int, offset: Int, value: Byte) { memory[checked(p, offset)] = value }

    fun load(p: Int, offset: Int): Byte = memory[checked(p, offset)]
}
