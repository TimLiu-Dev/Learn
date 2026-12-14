// Event-time tumbling windows with a watermark and allowed lateness, compared with
// processing-time windows; then a checkpoint, a crash and a replay.
import java.util.TreeMap

data class Event(val time: Int, val arrival: Int)       // seconds: when it happened, when it reached us

fun mmss(t: Int) = "%02d:%02d".format(t / 60, t % 60)

// Everything the operator must not lose, plus the input position it belongs to.
data class Snapshot(val position: Int, val counts: Map<Int, Int>, val maxSeen: Int, val fired: Set<Int>)

class WindowCounter(val size: Int, val delay: Int, val lateness: Int,
                    val sink: MutableMap<Int, Int>, val log: (String) -> Unit) {
    private var counts = TreeMap<Int, Int>()   // window start -> count, while the window is open or in lateness
    private var maxSeen = Int.MIN_VALUE
    private var fired = HashSet<Int>()
    val watermark get() = if (maxSeen == Int.MIN_VALUE) Int.MIN_VALUE else maxSeen - delay

    fun onEvent(t: Int) {
        val start = t - Math.floorMod(t, size)
        val end = start + size
        if (end + lateness <= watermark) { log("late ${mmss(t)} (watermark ${mmss(watermark)}) -> dropped"); return }
        counts.merge(start, 1, Int::plus)
        if (start in fired) emit(start, "late ${mmss(t)} -> update")       // late but allowed: refine
        maxSeen = maxOf(maxSeen, t)
        advance(watermark)
    }

    fun advance(wm: Int) {
        for (start in counts.headMap(wm - size, true).keys)                // every window with end <= wm
            if (fired.add(start)) emit(start, "watermark ${if (wm == Int.MAX_VALUE) "end" else mmss(wm)} -> fire")
        counts.headMap(wm - size - lateness, true).clear()                  // lateness is over: forget it
    }

    private fun emit(start: Int, why: String) {
        sink[start] = counts.getValue(start)                                // an upsert: re-emitting is harmless
        log("$why [${mmss(start)}, ${mmss(start + size)}) = ${counts[start]}")
    }

    fun snapshot(position: Int) = Snapshot(position, TreeMap(counts), maxSeen, HashSet(fired))
    fun restore(s: Snapshot) { counts = TreeMap(s.counts); maxSeen = s.maxSeen; fired = HashSet(s.fired) }
}

fun main() {
    val events = listOf(Event(10, 12), Event(25, 26), Event(40, 41), Event(63, 63), Event(55, 70),
                        Event(75, 75), Event(58, 80), Event(110, 95), Event(125, 110), Event(59, 130), Event(150, 140))

    val byArrival = events.groupingBy { it.arrival / 60 * 60 }.eachCount().mapKeys { mmss(it.key) }
    println("processing-time windows (by arrival): $byArrival")

    val results = TreeMap<Int, Int>()
    val w = WindowCounter(size = 60, delay = 10, lateness = 30, sink = results) { println("  $it") }
    println("event-time windows, delay 10 s, allowed lateness 30 s:")
    for (e in events) w.onEvent(e.time)
    w.advance(Int.MAX_VALUE)                                                   // end of input
    println("results: ${results.mapKeys { mmss(it.key) }}")

    // Checkpoint before input 5, crash before input 8, restore and replay from input 5.
    val sink = TreeMap<Int, Int>()                                             // external: survives the crash
    val first = WindowCounter(60, 10, 30, sink) {}
    var checkpoint: Snapshot? = null
    for ((i, e) in events.withIndex()) {
        if (i == 5) checkpoint = first.snapshot(position = i)
        if (i == 8) break                                                      // crash: in-memory state is gone
        first.onEvent(e.time)
    }
    val cp = checkpoint!!
    val second = WindowCounter(60, 10, 30, sink) {}
    second.restore(cp)
    for (e in events.drop(cp.position)) second.onEvent(e.time)
    second.advance(Int.MAX_VALUE)
    println("restored at input ${cp.position}, replayed ${events.size - cp.position} events; same results: ${sink == results}")

    val lost = TreeMap<Int, Int>()
    val amnesiac = WindowCounter(60, 10, 30, lost) {}                       // resumes at input 5, but with no state
    for (e in events.drop(cp.position)) amnesiac.onEvent(e.time)
    amnesiac.advance(Int.MAX_VALUE)
    println("resumed at input ${cp.position} without the state: ${lost.mapKeys { mmss(it.key) }}")

    val t = 65
    val starts = (t - Math.floorMod(t, 20) downTo t - 60 + 1 step 20).reversed()
    println("sliding 60 s every 20 s: ${mmss(t)} is in windows starting " + starts.joinToString { mmss(it) })
}
