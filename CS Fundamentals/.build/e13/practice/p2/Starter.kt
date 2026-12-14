enum class Signal { ACKED_ALL, DUP_ACKS, TIMEOUT }

data class Cc(val cwnd: Int, val ssthresh: Int)

fun step(s: Cc, signal: Signal): Cc = TODO("one round trip of Reno")

fun trace(signals: List<Signal>): List<Int> = TODO("start at Cc(1, 64); the cwnd after each signal")
