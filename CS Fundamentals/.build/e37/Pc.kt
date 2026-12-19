import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// pc.c's bounded buffer: one lock, two conditions, the same while loops.
class BoundedBuffer(private val cap: Int) {
    private val buf = IntArray(cap)
    private var head = 0
    private var count = 0
    private val lock = ReentrantLock()
    private val notFull = lock.newCondition()
    private val notEmpty = lock.newCondition()

    fun put(x: Int) = lock.withLock {
        while (count == cap) notFull.await()          // pthread_cond_wait
        buf[(head + count) % cap] = x
        count++
        notEmpty.signal()                             // pthread_cond_signal
    }

    fun take(): Int = lock.withLock {
        while (count == 0) notEmpty.await()
        val x = buf[head]
        head = (head + 1) % cap
        count--
        notFull.signal()
        x
    }
}

const val N = 100_000

fun main() {
    val b = BoundedBuffer(4)
    val sums = LongArray(2)
    val threads = listOf(
        Thread.ofVirtual().start { for (i in 1..N) b.put(i) },
        Thread.ofVirtual().start { for (i in 1..N) b.put(i) },
        Thread.ofVirtual().start { repeat(N) { sums[0] += b.take() } },
        Thread.ofVirtual().start { repeat(N) { sums[1] += b.take() } },
    )
    threads.forEach { it.join() }
    val expected = 2L * N * (N + 1) / 2
    println("consumed ${sums.sum()}, expected $expected: ${if (sums.sum() == expected) "ok" else "WRONG"}")

    // Virtual threads are user-level threads: many of them take turns on a few OS "carrier" threads.
    val carriers = ConcurrentHashMap.newKeySet<String>()
    val many = List(10_000) {
        Thread.ofVirtual().start {
            Thread.sleep(10)                          // blocking unmounts it from its carrier
            carriers += Thread.currentThread().toString().substringAfter('@')   // toString names the carrier
        }
    }
    many.forEach { it.join() }
    println("10000 virtual threads ran on ${carriers.size} carrier threads (varies by machine)")
}
