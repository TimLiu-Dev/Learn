class Seg(val offset: Long, val size: Long)

class ModelArena {
    var used = 0L          // bytes handed out so far, including alignment padding
        private set
    var alive = true
        private set

    fun alignUp(n: Long, align: Long): Long = (n + align - 1) and (align - 1).inv()

    fun allocate(size: Long, align: Long): Seg {
        require(align > 0 && align.countOneBits() == 1) { "alignment must be a power of two: $align" }
        check(alive) { "Already closed" }
        val offset = alignUp(used, align)
        used = offset + size
        return Seg(offset, size)
    }

    // Mistake: checks only the start offset, so a read that starts inside but runs off the end passes
    fun checkAccess(seg: Seg, offset: Long, width: Long) {
        check(alive) { "Already closed" }
        if (offset < 0 || offset >= seg.size) throw IndexOutOfBoundsException("offset $offset")
    }

    fun close() {
        check(alive) { "Already closed" }
        alive = false
    }
}
