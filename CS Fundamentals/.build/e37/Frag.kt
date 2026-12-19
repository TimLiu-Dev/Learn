// mm.c's allocator, block for block, over an IntArray of 8-byte words, so the numbers match the C run.
const val WORD = 8
const val MIN_BLOCK = 32
const val ARENA = 1 shl 17

class Heap(private val bestFit: Boolean) {
    private val words = IntArray(ARENA / WORD)      // only headers and footers are stored
    private val lo = WORD
    private val hi = ARENA - WORD
    var highWater = lo; private set

    init { mark(lo, hi - lo, false) }

    private fun sizeOf(b: Int) = words[b / WORD] and 1.inv()
    private fun used(b: Int) = words[b / WORD] and 1 == 1
    private fun mark(b: Int, size: Int, used: Boolean) {
        val tag = size or (if (used) 1 else 0)
        words[b / WORD] = tag                       // header
        words[(b + size - WORD) / WORD] = tag       // footer
    }

    private fun find(need: Int): Int? {
        var best: Int? = null
        var b = lo
        while (b < hi) {
            if (!used(b) && sizeOf(b) >= need) {
                if (!bestFit) return b
                if (best == null || sizeOf(b) < sizeOf(best)) best = b
            }
            b += sizeOf(b)
        }
        return best
    }

    fun malloc(n: Int): Int {                       // returns the payload address, 0 for NULL
        val need = (n + 2 * WORD + 15) and 15.inv()
        val b = find(need) ?: return 0
        val have = sizeOf(b)
        if (have - need >= MIN_BLOCK) { mark(b, need, true); mark(b + need, have - need, false) }
        else mark(b, have, true)
        highWater = maxOf(highWater, b + sizeOf(b))
        return b + WORD
    }

    fun free(p: Int) {
        var b = p - WORD
        var size = sizeOf(b)
        if (b + size < hi && !used(b + size)) size += sizeOf(b + size)
        if (b > lo && !used(b - WORD)) { b -= sizeOf(b - WORD); size += sizeOf(b) }
        mark(b, size, false)
    }

    fun check(): Int {
        var bad = 0; var prevFree = false; var b = lo
        while (b < hi) {
            if (words[b / WORD] != words[(b + sizeOf(b) - WORD) / WORD]) bad++
            if (!used(b) && prevFree) bad++
            prevFree = !used(b)
            b += sizeOf(b)
        }
        return bad
    }
}

var rng = 0
fun next(): Int { rng = rng xor (rng shl 13); rng = rng xor (rng ushr 17); rng = rng xor (rng shl 5); return rng }
fun nextBelow(n: Int) = (next().toUInt() % n.toUInt()).toInt()     // C's uint32_t % n

fun frag(bestFit: Boolean, name: String, seed: Int) {
    val heap = Heap(bestFit)
    rng = seed
    val slot = IntArray(64); val len = IntArray(64)
    var live = 0; var peak = 0; var fails = 0
    repeat(20000) {
        val s = nextBelow(64)
        if (slot[s] != 0) { heap.free(slot[s]); live -= len[s]; slot[s] = 0; return@repeat }
        val n = if (nextBelow(8) == 0) 256 + nextBelow(1792) else 8 + nextBelow(120)
        slot[s] = heap.malloc(n)
        if (slot[s] == 0) { fails++; return@repeat }
        len[s] = n; live += n
        peak = maxOf(peak, live)
    }
    val hw = heap.highWater - WORD
    println("  %-9s peak live %6d B, high water %6d B, overhead x%.2f, failed %d, check %d"
        .format(name, peak, hw, hw.toDouble() / peak, fails, heap.check()))
}

fun main() {
    for (seed in 1..5) {
        println("seed $seed")
        frag(false, "first fit", seed)
        frag(true, "best fit", seed)
    }
}
