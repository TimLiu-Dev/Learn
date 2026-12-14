class Node(val key: Int) { var left: Node? = null; var right: Node? = null; var height = 1 }

fun h(n: Node?) = n?.height ?: 0
fun update(n: Node) { n.height = 1 + maxOf(h(n.left), h(n.right)) }
fun rotateLeft(x: Node): Node { val y = x.right!!; x.right = y.left; y.left = x; update(x); update(y); return y }
fun rotateRight(y: Node): Node { val x = y.left!!; y.left = x.right; x.right = y; update(y); update(x); return x }

fun insert(n: Node?, key: Int): Node {
    if (n == null) return Node(key)
    if (key < n.key) n.left = insert(n.left, key) else n.right = insert(n.right, key)
    update(n)
    val b = h(n.left) - h(n.right)
    if (b < -1) {
        if (h(n.right!!.left) > h(n.right!!.right)) n.right = rotateRight(n.right!!)
        return rotateLeft(n)
    }
    if (b > 1) {
        if (h(n.left!!.right) > h(n.left!!.left)) n.left = rotateLeft(n.left!!)
        return rotateRight(n)
    }
    return n
}

fun main() {
    var root: Node? = null
    for (k in listOf(10, 20, 30, 40, 50)) root = insert(root, k)
    println("root=${root!!.key} height=${root.height}")
}
