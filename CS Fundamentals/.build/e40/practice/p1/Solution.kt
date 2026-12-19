// m is a 4x4 matrix stored row by row: entry (r, c) is m[4 * r + c].
fun transform(m: DoubleArray, v: DoubleArray): DoubleArray =
    DoubleArray(4) { r -> (0 until 4).sumOf { k -> m[4 * r + k] * v[k] } }

fun translate(x: Double, y: Double, z: Double) = doubleArrayOf(
    1.0, 0.0, 0.0, x,
    0.0, 1.0, 0.0, y,
    0.0, 0.0, 1.0, z,
    0.0, 0.0, 0.0, 1.0)

// Clip space -> pixel (x, y). null if the point is behind the camera (w <= 0).
fun toPixel(clip: DoubleArray, width: Int, height: Int): Pair<Double, Double>? {
    val w = clip[3]
    if (w <= 0) return null
    val nx = clip[0] / w; val ny = clip[1] / w                   // the perspective divide
    return Pair((nx + 1) / 2 * width, (1 - ny) / 2 * height)     // flip y: screen rows go down
}
