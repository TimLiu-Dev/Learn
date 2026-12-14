data class Ack(val ackNo: Int, val window: Int)

class Receiver(private val capacity: Int) {
    private var next = 0
    private val unread = StringBuilder()
    private val held = sortedMapOf<Int, String>()

    fun onSegment(seq: Int, data: String): Ack {
        if (seq > next) {
            held[seq] = data
        } else if (seq == next) {
            unread.append(data)                         // forgets the held segments the gap was blocking
            next += data.length
        }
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
