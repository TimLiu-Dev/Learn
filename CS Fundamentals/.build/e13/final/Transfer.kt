import java.util.ArrayDeque
import java.util.Random

// Reliable transfer over a simulated lossy channel, in virtual time (1 tick = 1 ms).
// Stop-and-wait is simply a sliding window of size 1.
const val DELAY = 10   // one-way delay, ms
const val RTO = 30     // retransmission timeout, ms (a little above the 21 ms round trip)
const val N = 1000     // packets to deliver

data class Msg(val seq: Int, val arrivesAt: Int)   // data: its sequence number; ACK: the next sequence expected

data class Result(val ms: Int, val sent: Int, val inOrder: Boolean)

fun run(window: Int, loss: Double, seed: Long): Result {
    val rnd = Random(seed)
    val toReceiver = ArrayDeque<Msg>()
    val toSender = ArrayDeque<Msg>()
    val delivered = mutableListOf<Int>()
    var base = 0; var next = 0; var timerStart = 0; var sent = 0   // sender: oldest unacked, next new, timer
    var expected = 0                                               // receiver: next in-order sequence number
    var now = 0
    while (base < N) {
        // 1. Receiver: accept only the next in-order packet; always answer with a cumulative ACK.
        while (toReceiver.peek()?.arrivesAt == now) {
            val m = toReceiver.poll()
            if (m.seq == expected) { delivered += m.seq; expected++ }
            if (rnd.nextDouble() >= loss) toSender.add(Msg(expected, now + DELAY))  // ACKs get lost too
        }
        // 2. Sender: an ACK for something new slides the window and restarts the timer.
        while (toSender.peek()?.arrivesAt == now) {
            val ack = toSender.poll().seq
            if (ack > base) { base = ack; timerStart = now }
        }
        // 3. Timeout: go back to the oldest unacknowledged packet and resend from there.
        if (base < next && now - timerStart >= RTO) { next = base; timerStart = now }
        // 4. Send at most one packet per ms, if the window has room.
        if (next < N && next < base + window) {
            if (next == base) timerStart = now
            if (rnd.nextDouble() >= loss) toReceiver.add(Msg(next, now + DELAY))
            next++
            sent++
        }
        now++
    }
    return Result(now, sent, delivered == List(N) { it })
}

fun main() {
    val windows = listOf(1, 8, 32)
    println("loss   packets/s: W=1 (stop-and-wait)   W=8      W=32    sends per packet (W=32)")
    var allOk = true
    for (loss in listOf(0.0, 0.01, 0.05, 0.10, 0.20)) {
        val results = windows.map { run(it, loss, 42) }
        allOk = allOk && results.all { it.inOrder }
        val rates = results.mapIndexed { i, r -> (if (i == 0) "%22.0f" else "%10.0f").format(N * 1000.0 / r.ms) }
        println("%4.0f%%".format(loss * 100) + rates.joinToString("") + "%12.2f".format(results.last().sent.toDouble() / N))
    }
    println(if (allOk) "every run delivered all 1000 packets once, in order" else "BUG: a run lost or reordered data")
}
