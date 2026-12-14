import java.util.Random
import kotlin.math.ln

class Node(val key: Int, val priority: Int) {
    var left: Node? = null
    var right: Node? = null
}

fun rotateRight(y: Node): Node { val x = y.left!!; y.left = x.right; x.right = y; return x }
fun rotateLeft(x: Node): Node { val y = x.right!!; x.right = y.left; y.left = x; return y }

// BST insert by key, then rotate the new node up while its priority beats its parent's (a min-heap).
fun insert(n: Node?, key: Int, priority: Int): Node {
    if (n == null) return Node(key, priority)
    if (key < n.key) {
        n.left = insert(n.left, key, priority)
        if (n.left!!.priority < n.priority) return rotateRight(n)
    } else if (key > n.key) {
        n.right = insert(n.right, key, priority)
        if (n.right!!.priority < n.priority) return rotateLeft(n)
    }
    return n
}

// Invariant checker: BST order on keys, heap order on priorities.
fun verify(n: Node?, lo: Int? = null, hi: Int? = null) {
    if (n == null) return
    check((lo == null || n.key > lo) && (hi == null || n.key < hi)) { "order broken at ${n.key}" }
    n.left?.let { check(it.priority >= n.priority) { "heap broken at ${it.key}" } }
    n.right?.let { check(it.priority >= n.priority) { "heap broken at ${it.key}" } }
    verify(n.left, lo, n.key); verify(n.right, n.key, hi)
}

fun plainInsert(n: Node?, key: Int): Node {                     // L20's BST, no rotations
    if (n == null) return Node(key, 0)
    if (key < n.key) n.left = plainInsert(n.left, key) else if (key > n.key) n.right = plainInsert(n.right, key)
    return n
}

fun shape(n: Node?): String = when {
    n == null -> "."
    n.left == null && n.right == null -> "${n.key}"
    else -> "(${shape(n.left)} ${n.key} ${shape(n.right)})"
}
fun height(n: Node?): Int = if (n == null) 0 else 1 + maxOf(height(n.left), height(n.right))
fun depthSum(n: Node?, d: Int = 1): Long = if (n == null) 0 else d + depthSum(n.left, d + 1) + depthSum(n.right, d + 1)

fun main() {
    // Sorted keys with hand-picked priorities: the treap is the plain BST built in priority order.
    val keys = listOf(1, 2, 3, 4, 5, 6, 7)
    val prios = listOf(40, 70, 20, 10, 60, 30, 50)
    var t: Node? = null
    for (i in keys.indices) t = insert(t, keys[i], prios[i])
    var p: Node? = null
    for (i in keys.indices.sortedBy { prios[it] }) p = plainInsert(p, keys[i])
    println("treap:                 ${shape(t)}")
    println("BST in priority order: ${shape(p)}")

    // Sorted input, random priorities: balanced in expectation, whatever the key order.
    val rnd = Random(42)
    for (n in listOf(1_000, 1_000_000)) {
        var root: Node? = null
        for (k in 1..n) root = insert(root, k, rnd.nextInt())
        verify(root)
        println("sorted n=%-8d height %2d   average depth %.1f   2 ln n = %.1f"
            .format(n, height(root), depthSum(root).toDouble() / n, 2 * ln(n.toDouble())))
    }
}
