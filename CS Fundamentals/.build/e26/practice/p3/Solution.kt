import java.util.TreeMap

class MinuteCounter(private val delay: Int) {
    private val open = TreeMap<Int, Int>()      // window start -> count
    private var maxSeen = Int.MIN_VALUE
    private var watermark = Int.MIN_VALUE
    var dropped = 0
        private set

    fun onEvent(t: Int): List<String> {
        val start = t - Math.floorMod(t, 60)
        if (start + 60 <= watermark) { dropped++; return emptyList() }   // its window already fired
        open.merge(start, 1, Int::plus)
        maxSeen = maxOf(maxSeen, t)
        watermark = maxSeen - delay
        return fire(watermark)
    }

    fun finish(): List<String> = fire(Int.MAX_VALUE)

    private fun fire(watermark: Int): List<String> {
        val ready = open.headMap(watermark - 60, true)     // start + 60 <= watermark
        val out = ready.map { (start, n) -> "$start=$n" }
        ready.clear()
        return out
    }
}
