data class Block(val start: Int, val size: Int, val free: Boolean)

class ListHeap(capacity: Int, private val bestFit: Boolean = false) {
    val blocks = mutableListOf(Block(0, capacity, true))   // address order, covering the whole heap

    fun malloc(n: Int): Int {
        val need = (n + 15) / 16 * 16
        TODO("find a free block of at least need bytes (first or best fit), split it, return its start or -1")
    }

    fun free(start: Int) {
        TODO("mark the block free, then merge it with a free right and a free left neighbour")
    }
}
