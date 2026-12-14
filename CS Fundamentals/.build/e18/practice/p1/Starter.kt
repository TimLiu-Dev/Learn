class Seg(val offset: Long, val size: Long)

class ModelArena {
    var used = 0L          // bytes handed out so far, including alignment padding
        private set
    var alive = true
        private set

    fun alignUp(n: Long, align: Long): Long = TODO("round n up to a multiple of align (a power of two)")

    fun allocate(size: Long, align: Long): Seg = TODO("check, align, slice, bump used")

    fun checkAccess(seg: Seg, offset: Long, width: Long) {
        TODO("closed? out of the slice?")
    }

    fun close() {
        TODO("a second close is an error")
    }
}
