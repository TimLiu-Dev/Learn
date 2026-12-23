package senior

import java.util.concurrent.atomic.AtomicReference

/** A lock-free stack. Android 17's MessageQueue uses the same idea for incoming messages. */
class TreiberStack<T> {
    private class Node<T>(val value: T, val next: Node<T>?)

    private val top = AtomicReference<Node<T>?>(null)

    fun push(value: T) {
        top.set(Node(value, top.get())) // TODO: another push can happen between get and set
    }

    fun pop(): T? {
        val old = top.get() ?: return null
        top.set(old.next) // TODO: two threads can pop the same value
        return old.value
    }
}
