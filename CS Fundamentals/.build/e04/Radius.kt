// Every place within r of q: the same pruning, with a fixed radius instead of a shrinking best.
import kotlin.random.Random

data class Pt(val x: Double, val y: Double) {
    operator fun get(axis: Int) = if (axis == 0) x else y
    fun dist2(o: Pt) = (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y)
}

class Node(val p: Pt, val axis: Int, val left: Node?, val right: Node?)

fun build(pts: MutableList<Pt>, depth: Int = 0): Node? {
    if (pts.isEmpty()) return null
    val axis = depth % 2
    pts.sortBy { it[axis] }
    val mid = pts.size / 2
    return Node(pts[mid], axis, build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size), depth + 1))
}

fun within(node: Node?, q: Pt, r: Double, out: MutableList<Pt> = mutableListOf()): MutableList<Pt> {
    if (node == null) return out
    if (q.dist2(node.p) <= r * r) out += node.p
    val diff = q[node.axis] - node.p[node.axis]
    if (diff <= r) within(node.left, q, r, out)          // the circle reaches left of (or onto) the split line
    if (diff >= -r) within(node.right, q, r, out)        // … and right of it
    return out
}

fun main() {
    val rnd = Random(5)
    val places = List(100_000) { Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)) }
    val root = build(places.toMutableList())
    var total = 0
    repeat(1000) {
        val q = Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)); val r = rnd.nextDouble(0.0, 3.0)
        val got = within(root, q, r).toSet()
        val expected = places.filter { q.dist2(it) <= r * r }.toSet()
        check(got == expected) { "q=$q r=$r" }
        total += got.size
    }
    println("1,000 random radius queries agree with a full scan ($total places found)")
    val me = Pt(50.0, 50.0)
    val near = within(root, me, 0.5).sortedBy { me.dist2(it) }
    println("${near.size} places within 0.5 km of (50, 50); closest %.3f km".format(Math.sqrt(me.dist2(near.first()))))
}
