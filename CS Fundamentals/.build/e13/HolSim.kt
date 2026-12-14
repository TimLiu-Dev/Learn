data class Packet(val stream: Char, val seq: Int, val arrivesAt: Int)

fun main() {
    // Three streams, four packets each, sent interleaved one per ms: A1 B1 C1 A2 B2 C2 ...
    // The path takes 10 ms one way. A2 is lost; its retransmission arrives at t = 40 ms.
    val wire = buildList {                                        // in sending order = transport order
        var t = 0
        for (seq in 1..4) for (s in "ABC") {
            val lost = s == 'A' && seq == 2
            add(Packet(s, seq, if (lost) 40 else t + 10))
            t++
        }
    }
    println("stream  all its packets arrived  ready over TCP  ready over QUIC")
    for (s in "ABC") {
        val mine = wire.indices.filter { wire[it].stream == s }
        val arrived = mine.maxOf { wire[it].arrivesAt }
        // TCP: one ordered byte stream. A byte is handed to the app only when
        // every earlier byte, from ANY stream, has arrived.
        val tcp = wire.take(mine.last() + 1).maxOf { it.arrivesAt }
        // QUIC: ordering is per stream, so only this stream's own packets matter.
        val quic = wire.filter { it.stream == s }.maxOf { it.arrivesAt }
        println("  %c     %8d ms              %5d ms        %5d ms".format(s, arrived, tcp, quic))
    }
}
