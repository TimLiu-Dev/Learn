class Counter2 {
    var value = 2; private set
    fun predict(): Boolean = value >= 2
    fun update(taken: Boolean) { value = if (taken) minOf(3, value + 1) else maxOf(0, value - 1) }
}

class Gshare(bits: Int) {
    private val mask = (1 shl bits) - 1
    private val table = Array(1 shl bits) { Counter2() }
    var history = 0; private set

    private fun counter(pc: Int) = table[(pc xor history) and mask]
    fun predict(pc: Int): Boolean = counter(pc).predict()
    fun update(pc: Int, taken: Boolean) {
        counter(pc).update(taken)                          // before history changes: same counter as predict
        history = ((history shl 1) or (if (taken) 1 else 0)) and mask
    }
}
