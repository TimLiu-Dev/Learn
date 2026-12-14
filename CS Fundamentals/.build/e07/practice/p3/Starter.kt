import java.util.concurrent.atomic.AtomicLongArray

const val PAD = 16   // 16 longs = 128 bytes: one cache line on Apple silicon, two on most x86 chips

class StripedCounter(private val stripes: Int) {
    private val cells = AtomicLongArray(stripes * PAD)

    // Pick a stripe from the hint (any Int, even negative), then spread stripes PAD slots apart.
    fun cellIndex(hint: Int): Int {
        TODO("stripe number in 0 until stripes, times PAD")
    }

    fun increment(hint: Int) {
        TODO("one atomic add on the chosen cell")
    }

    fun sum(): Long {
        TODO("add up every stripe's cell")
    }
}
