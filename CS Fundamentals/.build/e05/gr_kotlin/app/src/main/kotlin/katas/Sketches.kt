package katas

import java.util.PriorityQueue
import kotlin.math.E
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow

fun hash64(s: String): Long {                               // FNV-1a, then MurmurHash3's fmix64 (L56)
    var h = 0xcbf29ce484222325uL.toLong()
    for (b in s.toByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
    h = h xor (h ushr 33); h *= 0xff51afd7ed558ccduL.toLong()
    h = h xor (h ushr 33); h *= 0xc4ceb9fe1a85ec53uL.toLong()
    return h xor (h ushr 33)
}

class CountMin(epsilon: Double, delta: Double) {
    val w = ceil(E / epsilon).toInt()
    val d = ceil(ln(1 / delta)).toInt()
    private val table = Array(d) { IntArray(w) }

    private fun column(row: Int, h: Long) = Math.floorMod(h.toInt() + row * (h ushr 32).toInt(), w)

    fun add(key: String) { val h = hash64(key); for (r in 0 until d) table[r][column(r, h)]++ }

    fun estimate(key: String): Int { val h = hash64(key); return (0 until d).minOf { table[it][column(it, h)] } }
}

class Hll(val b: Int) {
    val m = 1 shl b
    private val reg = ByteArray(m)

    fun add(key: String) {
        val h = hash64(key)
        val j = (h ushr (64 - b)).toInt()
        val rho = minOf(java.lang.Long.numberOfLeadingZeros(h shl b) + 1, 64 - b + 1)
        if (rho > reg[j]) reg[j] = rho.toByte()
    }

    fun merge(other: Hll): Hll {
        require(other.b == b) { "can only merge sketches of the same size" }
        return Hll(b).also { out -> for (i in 0 until m) out.reg[i] = maxOf(reg[i], other.reg[i]) }
    }

    fun estimate(): Double {
        val alpha = when (m) { 16 -> 0.673; 32 -> 0.697; 64 -> 0.709; else -> 0.7213 / (1 + 1.079 / m) }
        val raw = alpha * m * m / reg.sumOf { 2.0.pow(-it.toInt()) }
        val zeros = reg.count { it.toInt() == 0 }
        return if (raw <= 2.5 * m && zeros > 0) m * ln(m.toDouble() / zeros) else raw
    }
}

// Top-k heavy hitters (CS168 §2.7): count-min estimates, plus a min-heap of the k best keys so far.
class HeavyHitters(private val k: Int, epsilon: Double = 0.0005, delta: Double = 0.01) {
    private val cm = CountMin(epsilon, delta)
    private val best = HashMap<String, Int>()               // key -> its estimate when last seen
    private val heap = PriorityQueue(compareBy<String>({ best.getValue(it) }, { it }))   // smallest on top

    val heapSize get() = heap.size

    fun add(key: String) {
        cm.add(key)
        val est = cm.estimate(key)
        when {
            key in best -> { heap.remove(key); best[key] = est; heap.add(key) }   // re-sift: O(k), fine for small k
            heap.size < k -> { best[key] = est; heap.add(key) }
            est > best.getValue(heap.peek()) -> {           // beats the weakest of the top k: swap them
                best.remove(heap.poll())
                best[key] = est
                heap.add(key)
            }
        }
    }

    fun top(): List<Pair<String, Int>> = best.entries.sortedWith(compareBy({ -it.value }, { it.key })).map { it.key to it.value }
}
