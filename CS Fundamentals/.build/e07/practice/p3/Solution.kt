import java.util.concurrent.atomic.AtomicLongArray

const val PAD = 16   // 16 longs = 128 bytes: one cache line on Apple silicon, two on most x86 chips

class StripedCounter(private val stripes: Int) {
    private val cells = AtomicLongArray(stripes * PAD)

    // Pick a stripe from the hint (any Int, even negative), then spread stripes PAD slots apart.
    fun cellIndex(hint: Int): Int = Math.floorMod(hint, stripes) * PAD   // floorMod: never negative (L48)

    fun increment(hint: Int) {
        cells.incrementAndGet(cellIndex(hint))
    }

    fun sum(): Long = (0 until stripes).sumOf { cells.get(it * PAD) }
}
