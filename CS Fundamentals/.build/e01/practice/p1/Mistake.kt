class Node(val key: Int) {
    var left: Node? = null
    var right: Node? = null
    var height = 1
}

fun h(n: Node?) = n?.height ?: 0
fun update(n: Node) { n.height = 1 + maxOf(h(n.left), h(n.right)) }
fun balance(n: Node) = h(n.left) - h(n.right)

fun rotateRight(y: Node): Node { val x = y.left!!; y.left = x.right; x.right = y; update(y); update(x); return x }
fun rotateLeft(x: Node): Node { val y = x.right!!; x.right = y.left; y.left = x; update(x); update(y); return y }

fun rebalance(n: Node): Node {
    update(n)
    val b = balance(n)
    if (b > 1) return rotateRight(n)                           // single rotations only
    if (b < -1) return rotateLeft(n)
    return n
}

fun insert(n: Node?, key: Int): Node {
    if (n == null) return Node(key)
    when {
        key < n.key -> n.left = insert(n.left, key)
        key > n.key -> n.right = insert(n.right, key)
        else -> return n
    }
    return rebalance(n)
}
