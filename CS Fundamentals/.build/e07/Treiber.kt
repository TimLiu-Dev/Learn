import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.LongAdder
import kotlin.concurrent.thread

// Treiber's stack (IBM, 1986): one AtomicReference to an immutable node; every change is one CAS on top.
class TreiberStack<T> {
    private class Node<T>(val value: T, val next: Node<T>?)
    private val top = AtomicReference<Node<T>?>(null)
    val retries = LongAdder()

    fun push(value: T) {
        while (true) {
            val old = top.get()
            if (top.compareAndSet(old, Node(value, old))) return   // a fresh node each time: no ABA (GC keeps old alive)
            retries.increment()
        }
    }

    fun pop(): T? {
        while (true) {
            val old = top.get() ?: return null
            if (top.compareAndSet(old, old.next)) return old.value
            retries.increment()
        }
    }
}

fun main() {
    val stack = TreiberStack<Int>()
    val threads = 4; val perThread = 200_000
    val start = CountDownLatch(1)
    val popped = List(threads) { ArrayList<Int>() }
    val workers = List(threads) { t ->
        thread {
            start.await()                                   // line everyone up, then go at once
            for (i in 0 until perThread) {
                stack.push(t * 1_000_000 + i)
                if (i % 2 == 1) stack.pop()?.let { popped[t] += it }
            }
        }
    }
    start.countDown()
    workers.forEach { it.join() }
    val all = popped.flatten() + generateSequence { stack.pop() }.toList()
    val expected = (0 until threads).flatMap { t -> (0 until perThread).map { t * 1_000_000 + it } }.toSet()
    println("pushed ${threads * perThread}, popped during run ${popped.sumOf { it.size }}, drained after ${all.size - popped.sumOf { it.size }}")
    println("every value exactly once: ${all.size == expected.size && all.toSet() == expected}")
    println("CAS retries: ${stack.retries.sum()}")
}
