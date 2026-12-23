package senior

import java.util.concurrent.locks.ReentrantLock

/** 1. Everyone needs two forks. Nobody may wait for ever. */
class Table(seats: Int) {
    private val forks = List(seats) { ReentrantLock() }

    fun eat(seat: Int, meal: () -> Unit) {
        val left = forks[seat]
        val right = forks[(seat + 1) % forks.size]
        left.lock()
        Thread.sleep(1) // makes the problem easy to see
        right.lock()
        meal()
        right.unlock()
        left.unlock()
    }
}

/** 2. Keeps the most recently used entries. Many threads use it at the same time. */
class Lru<K, V>(private val capacity: Int) {
    private val map = LinkedHashMap<K, V>()

    fun get(key: K): V? = map[key]
    fun put(key: K, value: V) { map[key] = value }
    val size get() = map.size
}

/** 3. Prints one letter per worker, in order: ABCABCABC. */
class Printer(private val workers: Int) {
    fun print(worker: Int, action: () -> Unit) {
        action() // TODO: wait for your turn, then wake the next worker
    }
}
