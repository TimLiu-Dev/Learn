class TwoStackQueue<T> {
    private val inbox = ArrayDeque<T>()     // used as a stack: addLast / removeLast
    private val outbox = ArrayDeque<T>()
    var moves = 0L                          // every push and pop on either stack
        private set

    fun enqueue(x: T) {
        inbox.addLast(x); moves++
    }

    fun dequeue(): T {
        if (outbox.isEmpty()) {
            if (inbox.isEmpty()) throw NoSuchElementException("queue is empty")
            while (inbox.isNotEmpty()) {     // each element makes this trip at most once
                outbox.addLast(inbox.removeLast()); moves += 2
            }
        }
        moves++
        return outbox.removeLast()
    }

    val size: Int get() = inbox.size + outbox.size
}
