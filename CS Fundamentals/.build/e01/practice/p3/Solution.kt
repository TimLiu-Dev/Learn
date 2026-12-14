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
        if (n.left!!.priority < n.priority) return rotateRight(n)   // child wins: lift it
    } else if (key > n.key) {
        n.right = insert(n.right, key, priority)
        if (n.right!!.priority < n.priority) return rotateLeft(n)
    }
    return n
}
