import java.util.Random
import java.util.TreeMap
import kotlin.math.abs

// A SortedMap-like AVL map: put, get, remove, size, firstKey, lastKey, floorKey, ceilingKey, keys.
class AvlMap<K : Comparable<K>, V> {
    private class Node<K, V>(val key: K, var value: V) {
        var left: Node<K, V>? = null
        var right: Node<K, V>? = null
        var height = 1
    }

    private var root: Node<K, V>? = null
    var size = 0
        private set

    private fun h(n: Node<K, V>?) = n?.height ?: 0
    private fun update(n: Node<K, V>) { n.height = 1 + maxOf(h(n.left), h(n.right)) }
    private fun balance(n: Node<K, V>) = h(n.left) - h(n.right)

    private fun rotateRight(y: Node<K, V>): Node<K, V> {
        val x = y.left!!; y.left = x.right; x.right = y; update(y); update(x); return x
    }
    private fun rotateLeft(x: Node<K, V>): Node<K, V> {
        val y = x.right!!; x.right = y.left; y.left = x; update(x); update(y); return y
    }
    private fun rebalance(n: Node<K, V>): Node<K, V> {
        update(n)
        val b = balance(n)
        if (b > 1) {
            if (balance(n.left!!) < 0) n.left = rotateLeft(n.left!!)       // LR becomes LL
            return rotateRight(n)
        }
        if (b < -1) {
            if (balance(n.right!!) > 0) n.right = rotateRight(n.right!!)   // RL becomes RR
            return rotateLeft(n)
        }
        return n
    }

    fun get(key: K): V? {
        var n = root
        while (n != null) {
            val c = key.compareTo(n.key)
            if (c == 0) return n.value
            n = if (c < 0) n.left else n.right
        }
        return null
    }
    fun containsKey(key: K) = get(key) != null              // values are non-null in this map

    /** Returns the previous value, or null, like Map.put. */
    fun put(key: K, value: V): V? {
        var old: V? = null
        fun put(n: Node<K, V>?): Node<K, V> {
            if (n == null) { size++; return Node(key, value) }
            val c = key.compareTo(n.key)
            when {
                c < 0 -> n.left = put(n.left)
                c > 0 -> n.right = put(n.right)
                else -> { old = n.value; n.value = value; return n }
            }
            return rebalance(n)
        }
        root = put(root)
        return old
    }

    /** Returns the removed value, or null, like Map.remove. */
    fun remove(key: K): V? {
        var old: V? = null
        fun removeMin(n: Node<K, V>): Node<K, V>? {
            val l = n.left ?: return n.right
            n.left = removeMin(l)
            return rebalance(n)
        }
        fun remove(n: Node<K, V>?): Node<K, V>? {
            if (n == null) return null
            val c = key.compareTo(n.key)
            var top: Node<K, V> = n
            when {
                c < 0 -> n.left = remove(n.left)
                c > 0 -> n.right = remove(n.right)
                else -> {
                    old = n.value; size--
                    val l = n.left ?: return n.right
                    val r = n.right ?: return l
                    var m: Node<K, V> = r                      // successor: smallest key on the right
                    while (true) m = m.left ?: break
                    m.right = removeMin(r)
                    m.left = l
                    top = m
                }
            }
            return rebalance(top)
        }
        root = remove(root)
        return old
    }

    fun firstKey(): K = generateSequence(root ?: throw NoSuchElementException()) { it.left }.last().key
    fun lastKey(): K = generateSequence(root ?: throw NoSuchElementException()) { it.right }.last().key

    /** Greatest key <= key, or null. */
    fun floorKey(key: K): K? {
        var n = root; var best: K? = null
        while (n != null) {
            val c = key.compareTo(n.key)
            if (c == 0) return n.key
            if (c < 0) n = n.left else { best = n.key; n = n.right }
        }
        return best
    }
    /** Least key >= key, or null. */
    fun ceilingKey(key: K): K? {
        var n = root; var best: K? = null
        while (n != null) {
            val c = key.compareTo(n.key)
            if (c == 0) return n.key
            if (c > 0) n = n.right else { best = n.key; n = n.left }
        }
        return best
    }

    fun keys(): List<K> = buildList { fun walk(n: Node<K, V>?) { if (n != null) { walk(n.left); add(n.key); walk(n.right) } }; walk(root) }
    fun height() = h(root)

    /** Invariant checker: order, stored heights, AVL balance, and size. */
    fun verify() {
        var count = 0
        fun walk(n: Node<K, V>?, lo: K?, hi: K?): Int {
            if (n == null) return 0
            count++
            check((lo == null || n.key > lo) && (hi == null || n.key < hi)) { "order broken at ${n.key}" }
            val hl = walk(n.left, lo, n.key); val hr = walk(n.right, n.key, hi)
            check(n.height == 1 + maxOf(hl, hr)) { "stale height at ${n.key}" }
            check(abs(hl - hr) <= 1) { "unbalanced at ${n.key}" }
            return n.height
        }
        walk(root, null, null)
        check(count == size) { "size says $size, tree has $count" }
    }
}

// Randomized differential test: the same random operations on AvlMap and java.util.TreeMap must agree.
fun main() {
    val rnd = Random(2026)
    val mine = AvlMap<Int, String>()
    val ref = TreeMap<Int, String>()
    val ops = 200_000
    var checks = 0
    for (i in 1..ops) {
        val k = rnd.nextInt(1_000)                         // small key range: plenty of updates and hits
        when (rnd.nextInt(4)) {
            0, 1 -> check(mine.put(k, "v$i") == ref.put(k, "v$i")) { "put($k) differs at op $i" }
            2 -> check(mine.remove(k) == ref.remove(k)) { "remove($k) differs at op $i" }
            else -> {
                check(mine.get(k) == ref[k]) { "get($k) differs at op $i" }
                check(mine.floorKey(k) == ref.floorKey(k)) { "floorKey($k) differs at op $i" }
                check(mine.ceilingKey(k) == ref.ceilingKey(k)) { "ceilingKey($k) differs at op $i" }
            }
        }
        check(mine.size == ref.size) { "size differs at op $i" }
        if (i % 1_000 == 0) {
            mine.verify(); checks++
            if (ref.isNotEmpty()) check(mine.firstKey() == ref.firstKey() && mine.lastKey() == ref.lastKey())
            check(mine.keys() == ref.keys.toList()) { "key order differs at op $i" }
        }
    }
    println("$ops random ops agree with TreeMap; invariants checked $checks times")
    println("final size ${mine.size}, height ${mine.height()}, first ${mine.firstKey()}, last ${mine.lastKey()}")
}
