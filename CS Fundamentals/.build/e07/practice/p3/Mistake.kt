import java.util.concurrent.atomic.AtomicLongArray

const val PAD = 16

class StripedCounter(private val stripes: Int) {
    private val cells = AtomicLongArray(stripes * PAD)

    // % keeps the sign of the hint, so a negative hash gives a negative index.
    fun cellIndex(hint: Int): Int = (hint % stripes) * PAD

    fun increment(hint: Int) {
        cells.incrementAndGet(cellIndex(hint))
    }

    fun sum(): Long = (0 until stripes).sumOf { cells.get(it * PAD) }
}
