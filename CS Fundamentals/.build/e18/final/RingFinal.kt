import java.lang.foreign.Arena
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.JAVA_INT
import java.nio.ByteOrder
import jdk.incubator.vector.IntVector
import jdk.incubator.vector.VectorOperators.ADD

val I = IntVector.SPECIES_PREFERRED

/** A ring of ints that lives outside the Java heap. Single-threaded. */
class OffHeapRing(arena: Arena, capacity: Int) {
    init { require(capacity.countOneBits() == 1) { "capacity must be a power of two" } }

    val slots: MemorySegment = arena.allocate(JAVA_INT, capacity.toLong())   // zeroed, 4-byte aligned
    private val mask = capacity - 1L
    private var head = 0L                 // ever-growing counters; slot = counter and mask
    private var tail = 0L

    val capacity get() = mask + 1
    val size get() = tail - head

    fun offer(value: Int): Boolean {
        if (size == capacity) return false
        slots.setAtIndex(JAVA_INT, tail++ and mask, value)
        return true
    }

    fun poll(): Int {
        check(size > 0) { "empty" }
        return slots.getAtIndex(JAVA_INT, head++ and mask)
    }

    /** Sum of every slot, wrapping on overflow: the same in any order, because Int + is associative. */
    fun checksumScalar(): Int {
        var sum = 0
        for (i in 0 until capacity) sum += slots.getAtIndex(JAVA_INT, i)
        return sum
    }

    fun checksumVector(): Int {
        var acc = IntVector.zero(I)
        val bytes = slots.byteSize()
        val step = I.vectorByteSize().toLong()
        var offset = 0L
        while (offset + step <= bytes) {
            acc = acc.add(IntVector.fromMemorySegment(I, slots, offset, ByteOrder.nativeOrder()))
            offset += step
        }
        var sum = acc.reduceLanes(ADD)
        while (offset < bytes) { sum += slots.get(JAVA_INT, offset); offset += 4 }
        return sum
    }
}

fun medianMicros(work: () -> Int): Double {
    val t = LongArray(21)
    var sink = 0
    for (round in -20 until 21) {                            // 20 warm-up rounds
        val start = System.nanoTime()
        sink += work()
        if (round >= 0) t[round] = System.nanoTime() - start
    }
    if (sink == 42) println()
    t.sort()
    return t[10] / 1000.0
}

fun main() {
    println("int lanes: ${I.length()}")
    val escaped: MemorySegment
    Arena.ofConfined().use { arena ->
        val ring = OffHeapRing(arena, 1 shl 20)              // 4 MiB off-heap
        repeat(3) { ring.offer(it) }
        println("poll: ${ring.poll()}, ${ring.poll()}; size ${ring.size}")
        var written = 0
        while (ring.offer(written)) written++                // fill, wrapping past the end
        println("full after $written more offers; size ${ring.size}")
        val s = ring.checksumScalar()
        val v = ring.checksumVector()
        println("checksum scalar $s, vector $v, equal ${s == v}")
        println("checksum scalar %.0f µs, vector %.0f µs (median of 21 after warm-up)".format(
            medianMicros(ring::checksumScalar), medianMicros(ring::checksumVector)))
        escaped = ring.slots
    }
    try {
        escaped.get(JAVA_INT, 0)
    } catch (e: IllegalStateException) {
        println("after close: ${e.message}")
    }
}
