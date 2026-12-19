class HeapError(message: String) : RuntimeException(message)

class Block(val size: Int, var live: Boolean)

class Heap(capacity: Int) {
    val memory = ByteArray(capacity)
    val blocks = sortedMapOf<Int, Block>()   // start address -> block, in address order
    var top = 8                              // next never-used address; 0..7 is the NULL page
        private set

    fun malloc(n: Int): Int =
        TODO("reuse the first freed block that fits, else bump top; 0 if no room")

    fun free(p: Int) {
        TODO("0: nothing; unknown: invalid free; already freed: double free")
    }

    fun store(p: Int, offset: Int, value: Byte) {
        TODO("check the block is live and the offset is inside it, then write")
    }

    fun load(p: Int, offset: Int): Byte =
        TODO("the same checks, then read")
}
