class TwoStackQueue<T> {
    private val inbox = ArrayDeque<T>()     // used as a stack: addLast / removeLast
    private val outbox = ArrayDeque<T>()
    var moves = 0L                          // every push and pop on either stack
        private set

    fun enqueue(x: T) {
        TODO("push onto inbox, count it")
    }

    fun dequeue(): T {
        TODO("if outbox is empty, move everything from inbox; then pop outbox. Empty queue: NoSuchElementException")
    }

    val size: Int get() = inbox.size + outbox.size
}
