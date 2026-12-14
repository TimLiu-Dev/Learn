// Bit-packing: every value stored in exactly `bits` bits, back to back in a LongArray (L48's shifts and masks).
object BitPack {
    fun width(max: Long): Int = 64 - java.lang.Long.numberOfLeadingZeros(max)     // bits needed for 0..max

    fun pack(values: LongArray, bits: Int): LongArray {
        if (bits == 0) return LongArray(0)                                       // all zeros: nothing to store
        val words = LongArray(((values.size.toLong() * bits + 63) / 64).toInt())
        for (i in values.indices) {
            val bit = i.toLong() * bits
            val w = (bit ushr 6).toInt(); val off = (bit and 63).toInt()
            words[w] = words[w] or (values[i] shl off)
            if (off + bits > 64) words[w + 1] = words[w + 1] or (values[i] ushr (64 - off))   // straddles two words
        }
        return words
    }

    fun get(words: LongArray, bits: Int, i: Int): Long {
        if (bits == 0) return 0
        val bit = i.toLong() * bits
        val w = (bit ushr 6).toInt(); val off = (bit and 63).toInt()
        var v = words[w] ushr off
        if (off + bits > 64) v = v or (words[w + 1] shl (64 - off))
        return if (bits == 64) v else v and ((1L shl bits) - 1)
    }
}

// Frame of reference: per block, store the minimum once and each value as a small offset from it.
class ForBlocks(values: LongArray, val block: Int = 1024) {
    val mins = LongArray((values.size + block - 1) / block)
    val widths = IntArray(mins.size)
    val packed = arrayOfNulls<LongArray>(mins.size)
    val size = values.size
    init {
        for (b in mins.indices) {
            val from = b * block; val to = minOf(values.size, from + block)
            var min = Long.MAX_VALUE; var max = Long.MIN_VALUE
            for (i in from until to) { min = minOf(min, values[i]); max = maxOf(max, values[i]) }
            mins[b] = min; widths[b] = BitPack.width(max - min)
            packed[b] = BitPack.pack(LongArray(to - from) { values[from + it] - min }, widths[b])
        }
    }
    fun bytes(): Long = mins.size * 9L + packed.sumOf { it!!.size * 8L }      // min (8) + width (1) + words
    fun sum(): Long {
        var s = 0L
        for (b in mins.indices) {
            val n = minOf(block, size - b * block); val words = packed[b]!!; val bits = widths[b]
            s += mins[b] * n
            if (bits > 0) for (i in 0 until n) s += BitPack.get(words, bits, i)
        }
        return s
    }
}

// Run-length encoding: (value, how many times in a row). This counts the runs.
fun runs(values: IntArray): Int {
    if (values.isEmpty()) return 0
    var r = 1
    for (i in 1 until values.size) if (values[i] != values[i - 1]) r++
    return r
}
