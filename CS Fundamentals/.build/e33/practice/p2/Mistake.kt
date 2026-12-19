class TwoStackQueue<T> {
    private val inbox = ArrayDeque<T>()
    private val outbox = ArrayDeque<T>()
    var moves = 0L
        private set

    fun enqueue(x: T) {
        inbox.addLast(x); moves++
    }

    // The mistake: pour everything across and back on every dequeue, to "keep inbox tidy".
    fun dequeue(): T {
        if (inbox.isEmpty()) throw NoSuchElementException("queue is empty")
        while (inbox.isNotEmpty()) { outbox.addLast(inbox.removeLast()); moves += 2 }
        val x = outbox.removeLast(); moves++
        while (outbox.isNotEmpty()) { inbox.addLast(outbox.removeLast()); moves += 2 }
        return x
    }

    val size: Int get() = inbox.size + outbox.size
}
