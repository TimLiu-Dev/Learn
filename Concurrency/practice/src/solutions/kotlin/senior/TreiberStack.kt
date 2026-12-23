package senior

import java.util.concurrent.atomic.AtomicReference

/** A lock-free stack. Android 17's MessageQueue uses the same idea for incoming messages. */
class TreiberStack<T> {
    private class Node<T>(val value: T, val next: Node<T>?)

    private val top = AtomicReference<Node<T>?>(null)

    fun push(value: T) {
        while (true) {
            val old = top.get()
            if (top.compareAndSet(old, Node(value, old))) return
        }
    }

    fun pop(): T? {
        while (true) {
            val old = top.get() ?: return null
            if (top.compareAndSet(old, old.next)) return old.value
        }
    }
}
