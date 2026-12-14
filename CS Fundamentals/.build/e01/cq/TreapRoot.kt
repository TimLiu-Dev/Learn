class Node(val key: Char, val priority: Int) { var left: Node? = null; var right: Node? = null }

fun rotateRight(y: Node): Node { val x = y.left!!; y.left = x.right; x.right = y; return x }
fun rotateLeft(x: Node): Node { val y = x.right!!; x.right = y.left; y.left = x; return y }

fun insert(n: Node?, key: Char, priority: Int): Node {
    if (n == null) return Node(key, priority)
    if (key < n.key) {
        n.left = insert(n.left, key, priority)
        if (n.left!!.priority < n.priority) return rotateRight(n)
    } else {
        n.right = insert(n.right, key, priority)
        if (n.right!!.priority < n.priority) return rotateLeft(n)
    }
    return n
}

fun main() {
    var root: Node? = null
    for ((key, priority) in listOf('A' to 5, 'B' to 3, 'C' to 9, 'D' to 1, 'E' to 7)) root = insert(root, key, priority)
    println("${root!!.key} ${root.left!!.key} ${root.right!!.key}")
}
