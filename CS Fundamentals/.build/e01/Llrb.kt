import java.util.Collections
import java.util.Random
import kotlin.math.log2

const val RED = true
const val BLACK = false

// color = the color of the link from the parent to this node (Sedgewick & Wayne's convention).
class Node<K : Comparable<K>>(val key: K, var color: Boolean) {
    var left: Node<K>? = null
    var right: Node<K>? = null
}

fun isRed(n: Node<*>?) = n?.color == RED

var flips = 0
var rotations = 0

fun <K : Comparable<K>> rotateLeft(h: Node<K>): Node<K> {     // a right-leaning red link now leans left
    val x = h.right!!
    h.right = x.left; x.left = h
    x.color = h.color; h.color = RED
    rotations++
    return x
}
fun <K : Comparable<K>> rotateRight(h: Node<K>): Node<K> {    // a left-leaning red link now leans right
    val x = h.left!!
    h.left = x.right; x.right = h
    x.color = h.color; h.color = RED
    rotations++
    return x
}
fun flipColors(h: Node<*>) {                                   // split a temporary 4-node
    h.color = !h.color; h.left!!.color = !h.left!!.color; h.right!!.color = !h.right!!.color
    flips++
}

class Llrb<K : Comparable<K>> {
    var root: Node<K>? = null

    fun put(key: K) {
        root = put(root, key)
        root!!.color = BLACK
    }

    private fun put(h: Node<K>?, key: K): Node<K> {
        if (h == null) return Node(key, RED)                  // a new key always joins an existing node
        val c = key.compareTo(h.key)
        if (c < 0) h.left = put(h.left, key) else if (c > 0) h.right = put(h.right, key)
        var n: Node<K> = h
        if (isRed(n.right) && !isRed(n.left)) n = rotateLeft(n)       // lean left
        if (isRed(n.left) && isRed(n.left!!.left)) n = rotateRight(n) // balance a 4-node
        if (isRed(n.left) && isRed(n.right)) flipColors(n)            // split it
        return n
    }

    // Invariant checker: BST order, no red right links, no two reds in a row, perfect black balance.
    fun verify(): Int {
        check(!isRed(root)) { "red root" }
        return verify(root, null, null)
    }
    private fun verify(n: Node<K>?, lo: K?, hi: K?): Int {     // returns black height
        if (n == null) return 0
        check((lo == null || n.key > lo) && (hi == null || n.key < hi)) { "order broken at ${n.key}" }
        check(!isRed(n.right)) { "red right link at ${n.key}" }
        check(!(isRed(n) && isRed(n.left))) { "two reds in a row at ${n.key}" }
        val bl = verify(n.left, lo, n.key)
        val br = verify(n.right, n.key, hi)
        check(bl == br) { "black heights differ at ${n.key}: $bl vs $br" }
        return bl + if (isRed(n)) 0 else 1
    }

    fun height(n: Node<K>? = root): Int = if (n == null) 0 else 1 + maxOf(height(n.left), height(n.right))

    // The 2-3 tree this LLRB stands for, one level per line: a red left child joins its parent's node.
    fun twoThree(): String {
        val levels = mutableListOf<String>()
        var level = listOfNotNull(root)
        while (level.isNotEmpty()) {
            val next = mutableListOf<Node<K>>()
            levels += level.joinToString(" ") { n ->
                val l = n.left
                if (isRed(l)) { next += listOfNotNull(l!!.left, l.right, n.right); "[${l.key} ${n.key}]" }
                else { next += listOfNotNull(n.left, n.right); "[${n.key}]" }
            }
            level = next
        }
        return levels.joinToString(" | ")
    }
}

fun main() {
    val t = Llrb<String>()
    for (k in "S E A R C H X M P L".split(" ")) {
        flips = 0; rotations = 0
        t.put(k)
        t.verify()
        println("put $k  rot=$rotations flip=$flips   ${t.twoThree()}")
    }
    println("sorted n   LLRB height   2-3 height   2 lg n   flips")
    for (n in listOf(1_000, 10_000, 100_000, 1_000_000)) {
        val s = Llrb<Int>()
        flips = 0
        for (k in 1..n) s.put(k)
        val blackHeight = s.verify()                           // every root-to-null path has this many black nodes
        println("%8d   %11d   %10d   %6.1f   %5d".format(n, s.height(), blackHeight, 2 * log2(n.toDouble()), flips))
    }
    val shuffled = (1..1_000_000).toMutableList().also { Collections.shuffle(it, Random(42)) }
    val r = Llrb<Int>()
    for (k in shuffled) r.put(k)
    println("shuffled 1,000,000: LLRB height ${r.height()}, 2-3 height ${r.verify()}")
}
