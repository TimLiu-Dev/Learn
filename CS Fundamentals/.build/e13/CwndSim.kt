// Reno's congestion window, one line per round trip, counted in segments (RFC 5681).
fun main() {
    val capacity = 24        // the path holds 24 segments; one more and a router queue drops something
    val timeoutAt = 21       // a burst of loss at this round kills the ACK clock entirely
    var cwnd = 1
    var ssthresh = 64
    for (rtt in 1..30) {
        val phase = if (cwnd < ssthresh) "slow start" else "avoidance "
        when {
            rtt == timeoutAt -> {                  // no ACKs come back: wait for the retransmission timer
                ssthresh = maxOf(cwnd / 2, 2)
                show(rtt, cwnd, phase, "TIMEOUT  -> ssthresh $ssthresh, cwnd 1")
                cwnd = 1
            }
            cwnd > capacity -> {                   // a drop, noticed through 3 duplicate ACKs
                ssthresh = maxOf(cwnd / 2, 2)
                show(rtt, cwnd, phase, "3 dup ACKs -> halve to $ssthresh")
                cwnd = ssthresh                    // fast recovery: carry on from half, not from 1
            }
            else -> {
                show(rtt, cwnd, phase, "")
                cwnd = if (cwnd < ssthresh) minOf(cwnd * 2, maxOf(ssthresh, 2)) else cwnd + 1
            }
        }
    }
}

fun show(rtt: Int, cwnd: Int, phase: String, event: String) =
    println("rtt %2d  cwnd %2d  %s %-33s %s".format(rtt, cwnd, phase, "#".repeat(cwnd), event).trimEnd())
