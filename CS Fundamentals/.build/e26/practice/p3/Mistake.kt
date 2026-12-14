import java.util.TreeMap

// Fires on the newest event time itself, with no delay: out-of-order events become "late".
class MinuteCounter(private val delay: Int) {
    private val open = TreeMap<Int, Int>()
    private var maxSeen = Int.MIN_VALUE
    var dropped = 0
        private set

    fun onEvent(t: Int): List<String> {
        val start = t - Math.floorMod(t, 60)
        if (start + 60 <= maxSeen) { dropped++; return emptyList() }
        open.merge(start, 1, Int::plus)
        maxSeen = maxOf(maxSeen, t)
        return fire(maxSeen)
    }

    fun finish(): List<String> = fire(Int.MAX_VALUE)

    private fun fire(watermark: Int): List<String> {
        val ready = open.headMap(watermark - 60, true)
        val out = ready.map { (start, n) -> "$start=$n" }
        ready.clear()
        return out
    }
}
