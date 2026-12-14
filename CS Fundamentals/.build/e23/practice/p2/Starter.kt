fun rle(values: IntArray): List<Pair<Int, Int>> = TODO("(value, run length) pairs")

fun unrle(runs: List<Pair<Int, Int>>): IntArray = TODO("expand the runs back into the column")

fun bitsNeeded(max: Long): Int = TODO("0 -> 0, 1 -> 1, 255 -> 8, 256 -> 9")

fun frameOfReference(values: LongArray): Pair<Long, Int> = TODO("(min, bits needed for max - min)")

fun packedBytes(values: LongArray): Long = TODO("8 + 1 + offsets at that width, rounded up to bytes")
