import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.LongAdder
import kotlin.concurrent.thread

const val PER_THREAD = 5_000_000

// Runs `threads` threads that each call inc PER_THREAD times; returns elapsed ms.
fun millis(threads: Int, inc: () -> Unit): Long {
    val start = System.nanoTime()
    List(threads) { thread { repeat(PER_THREAD) { inc() } } }.forEach { it.join() }
    return (System.nanoTime() - start) / 1_000_000
}

fun median(threads: Int, inc: () -> Unit) = List(5) { millis(threads, inc) }.sorted()[2]

fun main() {
    val atomic = AtomicLong()
    val adder = LongAdder()
    millis(4) { atomic.incrementAndGet() }; millis(4) { adder.increment() }    // warm-up
    println("threads  AtomicLong  LongAdder   (median ms for threads x 5M increments)")
    for (threads in listOf(1, 2, 4, 8, 16)) {
        println("%7d  %10d  %9d".format(threads, median(threads) { atomic.incrementAndGet() }, median(threads) { adder.increment() }))
    }
    println("sums agree with the work done: ${atomic.get() == adder.sum()}")
}
