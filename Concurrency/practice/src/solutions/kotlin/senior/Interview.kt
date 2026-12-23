package senior

import java.util.concurrent.Semaphore
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** Everyone takes the lower-numbered fork first, so no circle can form. */
class Table(seats: Int) {
    private val forks = List(seats) { ReentrantLock() }

    fun eat(seat: Int, meal: () -> Unit) {
        val other = (seat + 1) % forks.size
        forks[minOf(seat, other)].withLock {
            Thread.sleep(1)
            forks[maxOf(seat, other)].withLock { meal() }
        }
    }
}

/** get changes the order, so it needs the same lock as put. */
class Lru<K, V>(private val capacity: Int) {
    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<K, V>) = size > capacity
    }

    fun get(key: K): V? = synchronized(map) { map[key] }
    fun put(key: K, value: V) { synchronized(map) { map[key] = value } }
    val size get() = synchronized(map) { map.size }
}

/** One semaphore per worker. Only worker 0 may start. */
class Printer(private val workers: Int) {
    private val turns = List(workers) { Semaphore(if (it == 0) 1 else 0) }

    fun print(worker: Int, action: () -> Unit) {
        turns[worker].acquire()
        try { action() } finally { turns[(worker + 1) % workers].release() }
    }
}
