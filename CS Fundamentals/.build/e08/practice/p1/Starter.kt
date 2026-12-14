class Node(val key: Int, val left: Node?, val right: Node?)

fun insert(n: Node?, key: Int): Node {
    TODO("return a new root; copy the nodes on the path, share the rest")
}

fun keys(n: Node?): List<Int> = if (n == null) emptyList() else keys(n.left) + n.key + keys(n.right)
