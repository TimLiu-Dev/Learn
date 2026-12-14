fun laneCount(vectorBits: Int, elementBits: Int): Int = TODO("elements per vector")

fun loopBound(length: Int, lanes: Int): Int = TODO("largest multiple of lanes <= length")

fun sequentialSum(a: FloatArray): Float {
    var sum = 0f
    for (x in a) sum += x
    return sum
}

fun vectorSum(a: FloatArray, lanes: Int): Float {
    val acc = FloatArray(lanes)            // one running sum per lane
    TODO("vector part into acc, reduce the lanes in order, then the tail")
}
