package raft

import java.util.PriorityQueue
import java.util.Random

/** How badly the network behaves. Every message gets its own random delay, so messages also arrive out of order. */
data class Faults(val loss: Double = 0.0, val duplicate: Double = 0.0, val minDelay: Int = 2, val maxDelay: Int = 10)

/** Virtual time, an event queue and an unreliable network. One seed replays one history exactly. */
class World(seed: Long, var faults: Faults) {
    val rnd = Random(seed)
    var now = 0L
        private set
    private var seq = 0L
    private class Ev(val at: Long, val seq: Long, val action: () -> Unit)
    private val queue = PriorityQueue<Ev>(compareBy<Ev>({ it.at }, { it.seq }))
    private val cut = mutableSetOf<Pair<Int, Int>>()
    var sent = 0
    var lost = 0
    var duplicated = 0

    fun schedule(delayMs: Long, action: () -> Unit) { queue += Ev(now + delayMs, seq++, action) }

    fun runUntil(timeMs: Long) {
        while (queue.isNotEmpty() && queue.peek().at <= timeMs) {
            val ev = queue.poll()
            now = ev.at
            ev.action()
        }
        now = timeMs
    }

    fun linkUp(from: Int, to: Int) = (from to to) !in cut

    /** Send one message: it may be cut by a partition, lost, duplicated, and is delayed at random. */
    fun send(from: Int, to: Int, deliver: () -> Unit) {
        sent++
        if (!linkUp(from, to)) return
        if (rnd.nextDouble() < faults.loss) { lost++; return }
        val copies = if (rnd.nextDouble() < faults.duplicate) { duplicated++; 2 } else 1
        repeat(copies) {
            val delay = faults.minDelay + rnd.nextInt(faults.maxDelay - faults.minDelay + 1)
            schedule(delay.toLong()) { if (linkUp(from, to)) deliver() }
        }
    }

    /** Cut every link between [side] and the other servers 0 until n. Clients (addresses >= n) stay connected. */
    fun partition(side: Set<Int>, n: Int) {
        for (a in 0 until n) for (b in 0 until n) if ((a in side) != (b in side)) cut += a to b
    }

    fun heal() = cut.clear()
}
