const val RED = true
const val BLACK = false

class Node(val key: String, var color: Boolean) {
    var left: Node? = null
    var right: Node? = null
}

fun isRed(n: Node?) = n?.color == RED

fun rotateLeft(h: Node): Node {
    val x = h.right!!
    h.right = x.left; x.left = h
    x.color = h.color; h.color = RED
    return x
}
fun rotateRight(h: Node): Node {
    val x = h.left!!
    h.left = x.right; x.right = h
    x.color = h.color; h.color = RED
    return x
}
fun flipColors(h: Node) {
    h.color = !h.color; h.left!!.color = !h.left!!.color; h.right!!.color = !h.right!!.color
}

class Llrb {
    var root: Node? = null

    fun put(key: String) {
        root = put(root, key)
        root!!.color = BLACK
    }

    private fun put(h: Node?, key: String): Node {
        if (h == null) return Node(key, RED)
        if (key < h.key) h.left = put(h.left, key) else if (key > h.key) h.right = put(h.right, key)
        var n: Node = h
        if (isRed(n.right) && !isRed(n.left)) n = rotateLeft(n)       // a red link must lean left
        if (isRed(n.left) && isRed(n.left!!.left)) n = rotateRight(n) // two reds in a row: balance the 4-node
        if (isRed(n.left) && isRed(n.right)) flipColors(n)            // split the 4-node, pass the middle up
        return n
    }
}
