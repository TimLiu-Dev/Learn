import java.util.Collections
import java.util.IdentityHashMap
import java.util.Random

// An immutable singly linked list: a cons list.
sealed interface PList<out T>
data object Nil : PList<Nothing>
data class Cons<out T>(val head: T, val tail: PList<T>) : PList<T>

fun <T> PList<T>.prepend(x: T): PList<T> = Cons(x, this)       // O(1): the old list becomes the tail
fun <T> PList<T>.toList(): List<T> {
    val out = mutableListOf<T>()
    var cur = this
    while (cur is Cons) { out += cur.head; cur = cur.tail }
    return out
}

// A persistent BST: insert copies the nodes on the search path and shares everything else.
class Node(val key: Int, val left: Node?, val right: Node?)

fun insert(n: Node?, key: Int): Node = when {
    n == null -> Node(key, null, null)
    key < n.key -> Node(n.key, insert(n.left, key), n.right)   // new node; the right subtree is shared
    key > n.key -> Node(n.key, n.left, insert(n.right, key))   // new node; the left subtree is shared
    else -> n                                                   // already there: nothing to copy
}

fun contains(n: Node?, key: Int): Boolean = when {
    n == null -> false
    key < n.key -> contains(n.left, key)
    key > n.key -> contains(n.right, key)
    else -> true
}

// Every node object reachable from a root, compared by identity (===), not by key.
fun nodes(n: Node?, into: MutableSet<Node> = Collections.newSetFromMap(IdentityHashMap())): MutableSet<Node> {
    if (n != null) { into += n; nodes(n.left, into); nodes(n.right, into) }
    return into
}

fun main() {
    val a = Nil.prepend(1).prepend(2).prepend(3)
    val b = a.prepend(4)
    val c = a.prepend(5)
    println("a=${a.toList()} b=${b.toList()} c=${c.toList()}")
    println("b's tail is a: ${(b as Cons).tail === a}, c's tail is a: ${(c as Cons).tail === a}")

    val rnd = Random(42)
    var v1: Node? = null
    repeat(100_000) { v1 = insert(v1, rnd.nextInt(1_000_000)) }
    val v2 = insert(v1, -1)                                     // a new smallest key
    val old = nodes(v1)
    val new = nodes(v2)
    val shared = new.count { it in old }
    println("v1 has ${old.size} nodes, v2 has ${new.size} nodes")
    println("v2 made ${new.size - shared} new nodes and shares ${shared} with v1")
    println("v1 contains -1: ${contains(v1, -1)}; v2 contains -1: ${contains(v2, -1)}")
}
