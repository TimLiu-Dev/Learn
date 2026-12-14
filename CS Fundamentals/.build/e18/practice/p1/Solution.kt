class Seg(val offset: Long, val size: Long)

class ModelArena {
    var used = 0L          // bytes handed out so far, including alignment padding
        private set
    var alive = true
        private set

    // align is a power of two, so align - 1 is a mask of the low bits (L48)
    fun alignUp(n: Long, align: Long): Long = (n + align - 1) and (align - 1).inv()

    fun allocate(size: Long, align: Long): Seg {
        require(align > 0 && align.countOneBits() == 1) { "alignment must be a power of two: $align" }
        check(alive) { "Already closed" }
        val offset = alignUp(used, align)
        used = offset + size
        return Seg(offset, size)
    }

    fun checkAccess(seg: Seg, offset: Long, width: Long) {
        check(alive) { "Already closed" }                 // lifetime first, like the real API
        if (offset < 0 || offset + width > seg.size) {
            throw IndexOutOfBoundsException("[$offset, ${offset + width}) is outside a ${seg.size}-byte segment")
        }
    }

    fun close() {
        check(alive) { "Already closed" }
        alive = false
    }
}
