import java.util.Collections
import java.util.Random
import kotlin.math.abs
import kotlin.math.log2

class Node(val key: Int) {
    var left: Node? = null
    var right: Node? = null
    var height = 1                                   // nodes on the longest path down (L20's convention)
}

fun h(n: Node?) = n?.height ?: 0
fun balance(n: Node) = h(n.left) - h(n.right)        // +2 = too left-heavy, -2 = too right-heavy
fun update(n: Node) { n.height = 1 + maxOf(h(n.left), h(n.right)) }

// L20's rotation, plus height repair: the lower node first, then the new top.
fun rotateRight(y: Node): Node {
    val x = y.left!!
    y.left = x.right
    x.right = y
    update(y); update(x)
    return x
}
fun rotateLeft(x: Node): Node {
    val y = x.right!!
    x.right = y.left
    y.left = x
    update(x); update(y)
    return y
}

var lastCase = ""
var rotations = 0

// The four cases, named by the path from n down to the too-tall grandchild.
fun rebalance(n: Node): Node {
    update(n)
    val b = balance(n)
    return when {
        b > 1 && balance(n.left!!) >= 0 -> { lastCase = "LL: right at ${n.key}"; rotations++; rotateRight(n) }
        b > 1 -> { lastCase = "LR: left at ${n.left!!.key}, right at ${n.key}"; rotations += 2
                   n.left = rotateLeft(n.left!!); rotateRight(n) }
        b < -1 && balance(n.right!!) <= 0 -> { lastCase = "RR: left at ${n.key}"; rotations++; rotateLeft(n) }
        b < -1 -> { lastCase = "RL: right at ${n.right!!.key}, left at ${n.key}"; rotations += 2
                    n.right = rotateRight(n.right!!); rotateLeft(n) }
        else -> n
    }
}

// L20's recursive insert; the only new line is the rebalance on the way back up.
fun insert(n: Node?, key: Int): Node {
    if (n == null) return Node(key)
    when {
        key < n.key -> n.left = insert(n.left, key)
        key > n.key -> n.right = insert(n.right, key)
        else -> return n                             // duplicate: nothing changed below
    }
    return rebalance(n)
}

// Invariant checker: BST order, stored heights correct, every balance in -1..1. Returns the height.
fun verify(n: Node?, lo: Int? = null, hi: Int? = null): Int {
    if (n == null) return 0
    check((lo == null || n.key > lo) && (hi == null || n.key < hi)) { "order broken at ${n.key}" }
    val hl = verify(n.left, lo, n.key)
    val hr = verify(n.right, n.key, hi)
    check(n.height == 1 + maxOf(hl, hr)) { "stale height at ${n.key}" }
    check(abs(hl - hr) <= 1) { "unbalanced at ${n.key}: left $hl, right $hr" }
    return n.height
}

fun shape(n: Node?): String = when {
    n == null -> "."
    n.left == null && n.right == null -> "${n.key}"
    else -> "(${shape(n.left)} ${n.key} ${shape(n.right)})"
}

// L20's plain BST, built with a loop so a deep stick can't overflow the stack. Returns its height.
fun plainHeight(keys: IntRange): Int {
    val root = Node(keys.first)
    var tallest = 1
    for (k in keys.drop(1)) {
        var cur = root; var depth = 1
        while (true) {
            depth++
            val next = if (k < cur.key) cur.left else cur.right
            if (next == null) { if (k < cur.key) cur.left = Node(k) else cur.right = Node(k); break }
            cur = next
        }
        tallest = maxOf(tallest, depth)
    }
    return tallest
}

fun main() {
    for (keys in listOf(listOf(3, 2, 1), listOf(1, 2, 3), listOf(3, 1, 2), listOf(1, 3, 2))) {
        var root: Node? = null
        for (k in keys) root = insert(root, k)
        println("insert $keys  ${lastCase.padEnd(25)} -> ${shape(root)}")
    }
    println("sorted n   plain BST   AVL height   log2(n)   rotations")
    for (n in listOf(1_000, 10_000, 100_000, 1_000_000)) {
        var root: Node? = null
        rotations = 0
        for (k in 1..n) root = insert(root, k)
        val height = verify(root)                    // throws if any invariant is broken
        val plain = if (n <= 10_000) "%9d".format(plainHeight(1..n)) else "too slow"   // O(n^2) to build
        println("%8d   %9s   %10d   %7.2f   %9d".format(n, plain, height, log2(n.toDouble()), rotations))
    }
    val shuffled = (1..1_000_000).toMutableList().also { Collections.shuffle(it, Random(42)) }
    var root: Node? = null
    for (k in shuffled) root = insert(root, k)
    println("shuffled 1,000,000: AVL height ${verify(root)}")
}
