fun laneCount(vectorBits: Int, elementBits: Int): Int = vectorBits / elementBits

fun loopBound(length: Int, lanes: Int): Int = length - length % lanes

fun sequentialSum(a: FloatArray): Float {
    var sum = 0f
    for (x in a) sum += x
    return sum
}

fun vectorSum(a: FloatArray, lanes: Int): Float {
    val acc = FloatArray(lanes)            // one running sum per lane
    val bound = loopBound(a.size, lanes)
    var i = 0
    while (i < bound) {                    // one "vector add" per step: every lane at once
        for (lane in 0 until lanes) acc[lane] += a[i + lane]
        i += lanes
    }
    var sum = 0f
    for (lane in 0 until lanes) sum += acc[lane]   // reduceLanes(ADD)
    while (i < a.size) sum += a[i++]               // the tail
    return sum
}
