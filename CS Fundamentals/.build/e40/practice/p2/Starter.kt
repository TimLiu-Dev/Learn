// Positive on one side of the line a -> b, negative on the other, 0 exactly on it.
fun edge(ax: Double, ay: Double, bx: Double, by: Double, px: Double, py: Double): Double {
    TODO("(px - ax) * (by - ay) - (py - ay) * (bx - ax)")
}

// For a triangle with positive area, true if a -> b is a top or a left edge.
fun isTopLeft(ax: Double, ay: Double, bx: Double, by: Double) = by > ay || (by == ay && bx < ax)

// t = x0, y0, x1, y1, x2, y2 (either winding). Is the centre of pixel (x, y) inside?
fun covers(t: DoubleArray, x: Int, y: Int): Boolean {
    TODO("three edge tests; on an edge, only top-left edges count")
}
