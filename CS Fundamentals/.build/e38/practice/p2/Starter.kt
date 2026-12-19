class Counter2 {
    var value = 2; private set
    fun predict(): Boolean = TODO("2 and 3 mean taken")
    fun update(taken: Boolean) { TODO("count up to at most 3, down to at least 0") }
}

class Gshare(bits: Int) {
    private val mask = (1 shl bits) - 1
    private val table = Array(1 shl bits) { Counter2() }
    var history = 0; private set

    fun predict(pc: Int): Boolean = TODO("pick the counter at (pc xor history) and mask")
    fun update(pc: Int, taken: Boolean) { TODO("update that counter, then shift the outcome into history") }
}
