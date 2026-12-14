class Node(val key: Int, val priority: Int) {
    var left: Node? = null
    var right: Node? = null
}

fun rotateRight(y: Node): Node { val x = y.left!!; y.left = x.right; x.right = y; return x }
fun rotateLeft(x: Node): Node { val y = x.right!!; x.right = y.left; y.left = x; return y }

fun insert(n: Node?, key: Int, priority: Int): Node {
    if (n == null) return Node(key, priority)
    if (key < n.key) {
        n.left = insert(n.left, key, priority)
        // TODO: if the left child's priority is smaller, rotate it up
    } else if (key > n.key) {
        n.right = insert(n.right, key, priority)
        // TODO: if the right child's priority is smaller, rotate it up
    }
    return n
}
