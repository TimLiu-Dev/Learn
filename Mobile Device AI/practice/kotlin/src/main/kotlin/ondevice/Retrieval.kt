package ondevice

/**
 * Lesson L13. Scales [vector] to length 1, then stores each number as round(value * 127).
 * A vector of zeros stays all zeros.
 */
fun toInt8Unit(vector: FloatArray): ByteArray = TODO("Lesson L13")

/**
 * Lesson L13. Ids of the [k] vectors with the highest dot product with [query], best first.
 * On a tie, the smaller id comes first. Careful: a Byte is too small to hold the sum.
 */
fun topK(query: ByteArray, index: Map<String, ByteArray>, k: Int): List<String> =
    TODO("Lesson L13")

/**
 * Lesson L13. Reciprocal Rank Fusion: every ranking gives an id 1 / (k + position), with the
 * first position being 1. Returns all ids, highest total first. On a tie, the smaller id first.
 */
fun fuseRankings(rankings: List<List<String>>, k: Int = 60): List<String> = TODO("Lesson L13")
