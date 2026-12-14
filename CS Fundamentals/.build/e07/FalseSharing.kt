import java.util.concurrent.atomic.AtomicLongArray
import kotlin.concurrent.thread

// Two threads, each incrementing ONLY its own slot. No data is shared; only (maybe) a cache line.
fun millis(gap: Int): Long {
    val slots = AtomicLongArray(64)
    val start = System.nanoTime()
    val a = thread { repeat(50_000_000) { slots.incrementAndGet(0) } }
    val b = thread { repeat(50_000_000) { slots.incrementAndGet(gap) } }
    a.join(); b.join()
    return (System.nanoTime() - start) / 1_000_000
}

fun main() {
    millis(1); millis(32)                                    // warm-up: let the JIT compile the loops
    for (gap in listOf(1, 32)) {
        val runs = List(9) { millis(gap) }.sorted()
        println("slots 0 and %-2d (%3d bytes apart): best %4d ms, median %4d ms, worst %4d ms"
            .format(gap, gap * 8, runs[0], runs[4], runs[8]))
    }
}
