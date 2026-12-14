import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.LongAdder
import kotlin.concurrent.thread

// Michael & Scott (PODC 1996): a linked list with a dummy node; head and tail are both CAS'd.
class MsQueue<T> {
    private class Node<T>(val value: T?) { val next = AtomicReference<Node<T>?>(null) }
    private val head: AtomicReference<Node<T>>
    private val tail: AtomicReference<Node<T>>
    val helps = LongAdder()                      // times a thread finished someone else's enqueue

    init { val dummy = Node<T>(null); head = AtomicReference(dummy); tail = AtomicReference(dummy) }

    fun offer(value: T) {
        val node = Node(value)
        while (true) {
            val last = tail.get()
            val next = last.next.get()
            if (next == null) {
                if (last.next.compareAndSet(null, node)) {   // step 1: link the node (this is the real enqueue)
                    tail.compareAndSet(last, node)           // step 2: swing tail; fine if someone else already did
                    return
                }
            } else {
                tail.compareAndSet(last, next)               // tail is lagging: help, then retry
                helps.increment()
            }
        }
    }

    fun poll(): T? {
        while (true) {
            val first = head.get()
            val last = tail.get()
            val next = first.next.get() ?: return null       // only the dummy: empty
            if (first === last) { tail.compareAndSet(last, next); helps.increment(); continue }   // never let head pass tail
            if (head.compareAndSet(first, next)) return next.value   // next becomes the new dummy
        }
    }
}

fun main() {
    val q = MsQueue<Int>()
    val perProducer = 300_000
    val consumed = AtomicInteger()
    val producers = List(2) { p -> thread { for (i in 0 until perProducer) q.offer(p * 1_000_000 + i) } }
    val seen = List(2) { ArrayList<Int>() }
    val consumers = List(2) { c ->
        thread {
            while (consumed.get() < 2 * perProducer) {
                val v = q.poll() ?: continue
                seen[c] += v; consumed.incrementAndGet()
            }
        }
    }
    (producers + consumers).forEach { it.join() }
    // FIFO per producer: each consumer must see each producer's values in increasing order.
    val inOrder = seen.all { list -> (0..1).all { p -> list.filter { it / 1_000_000 == p }.zipWithNext().all { (a, b) -> a < b } } }
    val all = seen.flatten()
    println("consumed ${all.size} of ${2 * perProducer}, all distinct: ${all.toSet().size == all.size}, per-producer FIFO: $inOrder")
    println("helping steps: ${q.helps.sum()}")
}
