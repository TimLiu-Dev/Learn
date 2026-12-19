data class Block(val start: Int, val size: Int, val free: Boolean)

class ListHeap(capacity: Int, private val bestFit: Boolean = false) {
    val blocks = mutableListOf(Block(0, capacity, true))   // address order, covering the whole heap

    fun malloc(n: Int): Int {
        val need = (n + 15) / 16 * 16
        val fits = blocks.withIndex().filter { it.value.free && it.value.size >= need }
        val (i, b) = (if (bestFit) fits.minByOrNull { it.value.size } else fits.firstOrNull()) ?: return -1
        blocks[i] = Block(b.start, need, false)
        if (b.size > need) blocks.add(i + 1, Block(b.start + need, b.size - need, true))   // split
        return b.start
    }

    fun free(start: Int) {
        var i = blocks.indexOfFirst { it.start == start }
        var b = blocks[i].copy(free = true)
        if (i + 1 < blocks.size && blocks[i + 1].free) {                 // coalesce right
            b = b.copy(size = b.size + blocks[i + 1].size)
            blocks.removeAt(i + 1)
        }
        if (i > 0 && blocks[i - 1].free) {                               // coalesce left
            b = Block(blocks[i - 1].start, blocks[i - 1].size + b.size, true)
            blocks.removeAt(i)
            i--
        }
        blocks[i] = b
    }
}
