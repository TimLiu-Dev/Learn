class Node(val key: Int, val left: Node?, val right: Node?)

fun copyAll(n: Node?): Node? = if (n == null) null else Node(n.key, copyAll(n.left), copyAll(n.right))

// Correct values, but it copies the whole tree on every insert: nothing is shared.
fun insert(n: Node?, key: Int): Node = when {
    n == null -> Node(key, null, null)
    key < n.key -> Node(n.key, insert(n.left, key), copyAll(n.right))
    key > n.key -> Node(n.key, copyAll(n.left), insert(n.right, key))
    else -> copyAll(n)!!
}

fun keys(n: Node?): List<Int> = if (n == null) emptyList() else keys(n.left) + n.key + keys(n.right)
