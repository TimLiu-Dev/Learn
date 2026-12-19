// m is a 4x4 matrix stored row by row: entry (r, c) is m[4 * r + c].
fun transform(m: DoubleArray, v: DoubleArray): DoubleArray {
    TODO("entry r of the result is row r of m dotted with v")
}

fun translate(x: Double, y: Double, z: Double): DoubleArray {
    TODO("the identity, with x, y, z in the last column")
}

// Clip space -> pixel (x, y). null if the point is behind the camera (w <= 0).
fun toPixel(clip: DoubleArray, width: Int, height: Int): Pair<Double, Double>? {
    TODO("perspective divide, then the viewport")
}
