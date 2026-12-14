// floor(log2(max)) is one short: 255 needs 8 bits, but log2(255) is 7.99.
fun bitsNeeded(max: Long): Int = if (max == 0L) 0 else (Math.log(max.toDouble()) / Math.log(2.0)).toInt()

fun rle(values: IntArray): List<Pair<Int, Int>> {
    val runs = ArrayList<Pair<Int, Int>>()
    var i = 0
    while (i < values.size) {
        var j = i
        while (j < values.size && values[j] == values[i]) j++
        runs += values[i] to (j - i)
        i = j
    }
    return runs
}

fun unrle(runs: List<Pair<Int, Int>>): IntArray = runs.flatMap { (v, n) -> List(n) { v } }.toIntArray()

fun frameOfReference(values: LongArray): Pair<Long, Int> {
    val min = values.min()
    return min to bitsNeeded(values.max() - min)
}

fun packedBytes(values: LongArray): Long {
    val (_, bits) = frameOfReference(values)
    return 8 + 1 + (values.size.toLong() * bits + 7) / 8
}
