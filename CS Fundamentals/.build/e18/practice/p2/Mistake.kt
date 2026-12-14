fun laneCount(vectorBits: Int, elementBits: Int): Int = vectorBits / elementBits

fun loopBound(length: Int, lanes: Int): Int = length - length % lanes

fun sequentialSum(a: FloatArray): Float {
    var sum = 0f
    for (x in a) sum += x
    return sum
}

// Mistake: forgets the tail, so any length that isn't a multiple of lanes loses elements
fun vectorSum(a: FloatArray, lanes: Int): Float {
    val acc = FloatArray(lanes)
    val bound = loopBound(a.size, lanes)
    var i = 0
    while (i < bound) {
        for (lane in 0 until lanes) acc[lane] += a[i + lane]
        i += lanes
    }
    var sum = 0f
    for (lane in 0 until lanes) sum += acc[lane]
    return sum
}
