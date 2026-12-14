import java.util.concurrent.atomic.AtomicReference

class LockFreeStack<T> {
    private class Node<T>(val value: T, val next: Node<T>?)
    private val top = AtomicReference<Node<T>?>(null)

    fun push(value: T) {
        TODO("read top, build a node pointing at it, CAS it in; retry on failure")
    }

    fun pop(): T? {
        TODO("read top; if null, return null; CAS top to top.next; retry on failure")
    }
}
