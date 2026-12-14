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
    TODO("update best with node.p, search the near side, then the far side only if it could be closer")
}
