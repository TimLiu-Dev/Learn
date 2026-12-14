data class Ack(val ackNo: Int, val window: Int)

class Receiver(private val capacity: Int) {
    private var next = 0                                // next byte offset we expect
    private val unread = StringBuilder()                // in-order bytes the app hasn't read yet
    private val held = sortedMapOf<Int, String>()       // out-of-order segments, by offset

    fun onSegment(seq: Int, data: String): Ack {
        TODO("append in-order data (and any held segments it unlocks), hold early data, ignore duplicates; return ack()")
    }

    fun read(max: Int): String = TODO("take up to max bytes from the front of unread")

    private fun ack() = Ack(next, capacity - unread.length)
}
