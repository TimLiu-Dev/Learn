class Node(val key: Int, val left: Node?, val right: Node?)

fun insert(n: Node?, key: Int): Node {
    if (n == null) return Node(key, null, null)
    if (key < n.key) {
        val left = insert(n.left, key)
        return if (left === n.left) n else Node(n.key, left, n.right)    // copy this node, share the right subtree
    }
    if (key > n.key) {
        val right = insert(n.right, key)
        return if (right === n.right) n else Node(n.key, n.left, right) // copy this node, share the left subtree
    }
    return n                                                             // already present: share everything
}

fun keys(n: Node?): List<Int> = if (n == null) emptyList() else keys(n.left) + n.key + keys(n.right)
