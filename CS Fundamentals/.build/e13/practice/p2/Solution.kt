enum class Signal { ACKED_ALL, DUP_ACKS, TIMEOUT }

data class Cc(val cwnd: Int, val ssthresh: Int)

fun step(s: Cc, signal: Signal): Cc = when (signal) {
    Signal.ACKED_ALL ->
        if (s.cwnd < s.ssthresh) s.copy(cwnd = minOf(s.cwnd * 2, s.ssthresh))  // slow start
        else s.copy(cwnd = s.cwnd + 1)                                        // additive increase
    Signal.DUP_ACKS -> maxOf(s.cwnd / 2, 2).let { Cc(cwnd = it, ssthresh = it) } // multiplicative decrease
    Signal.TIMEOUT -> Cc(cwnd = 1, ssthresh = maxOf(s.cwnd / 2, 2))            // start over from 1
}

fun trace(signals: List<Signal>): List<Int> =
    signals.runningFold(Cc(1, 64), ::step).drop(1).map { it.cwnd }
