// Positive on one side of the line a -> b, negative on the other, 0 exactly on it.
fun edge(ax: Double, ay: Double, bx: Double, by: Double, px: Double, py: Double) =
    (px - ax) * (by - ay) - (py - ay) * (bx - ax)

// For a triangle with positive area, true if a -> b is a top or a left edge.
fun isTopLeft(ax: Double, ay: Double, bx: Double, by: Double) = by > ay || (by == ay && bx < ax)

// t = x0, y0, x1, y1, x2, y2 (either winding). Is the centre of pixel (x, y) inside?
fun covers(t: DoubleArray, x: Int, y: Int): Boolean {
    var v = t
    val area = edge(v[0], v[1], v[2], v[3], v[4], v[5])
    if (area == 0.0) return false                                  // flat: nothing is inside
    if (area < 0) v = doubleArrayOf(t[0], t[1], t[4], t[5], t[2], t[3])   // swap two corners: area > 0
    val px = x + 0.5; val py = y + 0.5
    fun ok(i: Int, j: Int): Boolean {
        val e = edge(v[i], v[i + 1], v[j], v[j + 1], px, py)
        return e >= 0          // the mistake: every pixel on an edge counts, for both triangles
    }
    return ok(0, 2) && ok(2, 4) && ok(4, 0)
}
