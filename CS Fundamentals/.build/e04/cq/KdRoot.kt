data class Pt(val x: Int, val y: Int) {
    operator fun get(axis: Int) = if (axis == 0) x else y
    override fun toString() = "($x,$y)"
}

class Node(val p: Pt, val left: Node?, val right: Node?)

fun build(pts: MutableList<Pt>, depth: Int = 0): Node? {
    if (pts.isEmpty()) return null
    pts.sortBy { it[depth % 2] }
    val mid = pts.size / 2
    return Node(pts[mid], build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size), depth + 1))
}

fun main() {
    val root = build(mutableListOf(Pt(2, 3), Pt(5, 4), Pt(9, 6), Pt(4, 7), Pt(8, 1)))!!
    println("${root.p} ${root.left?.p} ${root.right?.p}")
}
