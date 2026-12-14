fun main() {
    var cwnd = 10
    val ssthresh = 8
    repeat(3) { cwnd = if (cwnd < ssthresh) cwnd * 2 else cwnd + 1 }
    cwnd = maxOf(cwnd / 2, 2)        // three duplicate ACKs
    println(cwnd)
}
