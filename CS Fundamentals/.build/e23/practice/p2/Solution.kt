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

fun bitsNeeded(max: Long): Int = 64 - java.lang.Long.numberOfLeadingZeros(max)

fun frameOfReference(values: LongArray): Pair<Long, Int> {
    val min = values.min()
    return min to bitsNeeded(values.max() - min)
}

fun packedBytes(values: LongArray): Long {
    val (_, bits) = frameOfReference(values)
    return 8 + 1 + (values.size.toLong() * bits + 7) / 8
}
