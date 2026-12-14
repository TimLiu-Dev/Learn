fun signature(v: DoubleArray, planes: List<DoubleArray>): Int {
    var sig = 0
    for ((i, p) in planes.withIndex()) {
        val d = p.indices.sumOf { p[it] * v[it] }
        if (d >= 0) sig = sig or (1 shl i)                      // the side of hyperplane i
    }
    return sig
}

fun hamming(a: Int, b: Int): Int = Integer.bitCount(a xor b)     // xor marks the differing bits

fun estimateAngle(a: Int, b: Int, bits: Int): Double = hamming(a, b).toDouble() / bits * 180
