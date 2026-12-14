data class Pt(val x: Double, val y: Double) {
    operator fun get(axis: Int) = if (axis == 0) x else y
    fun dist2(o: Pt) = (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y)
}

class Node(val p: Pt, val axis: Int, val left: Node?, val right: Node?)

// Given: split at the median, alternating x and y.
fun build(pts: MutableList<Pt>, depth: Int = 0): Node? {
    if (pts.isEmpty()) return null
    val axis = depth % 2
    pts.sortBy { it[axis] }
    val mid = pts.size / 2
    return Node(pts[mid], axis, build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size), depth + 1))
}

var visited = 0                                          // the checks read this

fun nearest(node: Node?, q: Pt, best: Pt?): Pt? {
    if (node == null) return best
    visited++
    var b = if (best == null || q.dist2(node.p) < q.dist2(best)) node.p else best
    val diff = q[node.axis] - node.p[node.axis]          // signed distance from q to the splitting line
    val near = if (diff < 0) node.left else node.right
    val far = if (diff < 0) node.right else node.left
    b = nearest(near, q, b)!!
    if (diff * diff < q.dist2(b)) b = nearest(far, q, b)!!   // the line is closer than the best: look across
    return b
}
