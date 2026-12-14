import java.util.TreeMap

class MinuteCounter(private val delay: Int) {
    private val open = TreeMap<Int, Int>()      // window start -> count
    private var maxSeen = Int.MIN_VALUE
    var dropped = 0
        private set

    fun onEvent(t: Int): List<String> {
        TODO("drop late events, count the rest, then fire every window whose end <= watermark")
    }

    fun finish(): List<String> = fire(Int.MAX_VALUE)

    private fun fire(watermark: Int): List<String> {
        TODO("remove and report each open window with start + 60 <= watermark, oldest first")
    }
}
