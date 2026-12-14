import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.LongAdder
import kotlin.concurrent.thread

// Immutable snapshot: one CAS swaps the whole thing, so count and max can never disagree.
data class Stats(val count: Long, val max: Long)

val stats = AtomicReference(Stats(0, Long.MIN_VALUE))
val attempts = LongAdder()      // how often the update function ran
val retries = LongAdder()       // how often our own CAS lost

// The CAS loop written out: read, compute a new immutable value, try to swap, retry if someone beat us.
fun recordByHand(x: Long) {
    while (true) {
        val old = stats.get()
        val new = Stats(old.count + 1, maxOf(old.max, x))
        if (stats.compareAndSet(old, new)) return
        retries.increment()
    }
}

// The same loop, packaged: updateAndGet may run the lambda more than once.
fun record(x: Long) {
    stats.updateAndGet { old ->
        attempts.increment()
        Stats(old.count + 1, maxOf(old.max, x))
    }
}

fun main() {
    val workers = List(4) { t ->
        thread {
            for (i in 0 until 250_000) {
                val x = (i * 31L + t * 7L) % 1_000_003
                if (i % 2 == 0) recordByHand(x) else record(x)
            }
        }
    }
    workers.forEach { it.join() }
    println(stats.get())
    println("lambda ran ${attempts.sum()} times for 500000 updates; hand loop retried ${retries.sum()} times")
}
