// A 2-d tree: split the points at the median x, then the median y, alternating.
// Nearest-neighbour search skips any subtree whose side of the split is farther than the best so far.
import kotlin.random.Random

data class Pt(val x: Double, val y: Double) {
    operator fun get(axis: Int) = if (axis == 0) x else y
    fun dist2(o: Pt) = (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y)   // squared: no sqrt needed to compare
}

class Node(val p: Pt, val axis: Int, val left: Node?, val right: Node?)

fun build(pts: MutableList<Pt>, depth: Int = 0): Node? {
    if (pts.isEmpty()) return null
    val axis = depth % 2
    pts.sortBy { it[axis] }                              // simple: O(n log n) per level, O(n log² n) total
    val mid = pts.size / 2                               // the median splits the points in half
    return Node(pts[mid], axis,
        build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size), depth + 1))
}

var visited = 0

fun nearest(node: Node?, q: Pt, best: Pt?): Pt? {
    if (node == null) return best
    visited++
    var b = if (best == null || q.dist2(node.p) < q.dist2(best)) node.p else best
    val diff = q[node.axis] - node.p[node.axis]          // which side of the split q is on, and how far
    val (near, far) = if (diff < 0) node.left to node.right else node.right to node.left
    b = nearest(near, q, b)!!
    if (diff * diff < q.dist2(b)) b = nearest(far, q, b)!!   // prune: the far side can't be closer
    return b
}

fun main() {
    val rnd = Random(2)
    val places = MutableList(100_000) { Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)) }   // km in a 100 x 100 area
    var t0 = System.nanoTime()
    val root = build(places.toMutableList())
    println("built a 2-d tree of ${places.size} places in %.0f ms".format((System.nanoTime() - t0) / 1e6))

    val queries = List(1000) { Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)) }
    t0 = System.nanoTime()
    val brute = queries.map { q -> places.minBy { q.dist2(it) } }
    val tb = (System.nanoTime() - t0) / 1e6
    visited = 0
    t0 = System.nanoTime()
    val fast = queries.map { q -> nearest(root, q, null)!! }
    val tk = (System.nanoTime() - t0) / 1e6
    val same = queries.indices.all { queries[it].dist2(brute[it]) == queries[it].dist2(fast[it]) }
    println("1,000 nearest-place queries: brute %.0f ms, 2-d tree %.1f ms; same distances: %b".format(tb, tk, same))
    println("average nodes visited per query: ${visited / queries.size} of ${places.size}")

    val q = Pt(50.0, 50.0)
    val p = nearest(root, q, null)!!
    println("nearest to (50, 50): (%.3f, %.3f), %.3f km away".format(p.x, p.y, Math.sqrt(q.dist2(p))))
}
