data class Ack(val ackNo: Int, val window: Int)

class Receiver(private val capacity: Int) {
    private var next = 0                                // next byte offset we expect
    private val unread = StringBuilder()                // in-order bytes the app hasn't read yet
    private val held = sortedMapOf<Int, String>()       // out-of-order segments, by offset

    fun onSegment(seq: Int, data: String): Ack {
        if (seq > next) {
            held[seq] = data                            // a gap before it: keep it for later
        } else if (seq == next) {
            unread.append(data)
            next += data.length
            while (true) {                              // the gap may be filled now
                val waiting = held.remove(next) ?: break
                unread.append(waiting)
                next += waiting.length
            }
        }                                               // seq < next: a duplicate we already have
        return ack()
    }

    fun read(max: Int): String {
        val n = minOf(max, unread.length)
        val taken = unread.substring(0, n)
        unread.delete(0, n)
        return taken
    }

    private fun ack() = Ack(next, capacity - unread.length)
}
