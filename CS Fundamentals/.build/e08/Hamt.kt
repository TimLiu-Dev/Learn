import java.util.Collections
import java.util.IdentityHashMap

// A HAMT-lite: a 32-way trie on the key's hash, 5 bits per level, with path copying.
sealed interface Slot<K, V>
class Leaf<K, V>(val hash: Int, val key: K, val value: V) : Slot<K, V>
class Collision<K, V>(val hash: Int, val entries: List<Pair<K, V>>) : Slot<K, V>   // same full hash
class Branch<K, V>(val bitmap: Int, val slots: Array<Slot<K, V>>) : Slot<K, V>     // only the used slots

fun index(hash: Int, shift: Int) = (hash ushr shift) and 31                       // the next 5 bits: 0..31
fun position(bitmap: Int, bit: Int) = Integer.bitCount(bitmap and (bit - 1))      // ones below the bit

fun <K, V> get(root: Branch<K, V>, key: K): V? {
    val h = key.hashCode()
    var node: Branch<K, V> = root
    var shift = 0
    while (true) {
        val bit = 1 shl index(h, shift)
        if (node.bitmap and bit == 0) return null                                  // empty slot: a miss
        when (val s = node.slots[position(node.bitmap, bit)]) {
            is Leaf -> return if (s.key == key) s.value else null
            is Collision -> return s.entries.firstOrNull { it.first == key }?.second
            is Branch -> { node = s; shift += 5 }
        }
    }
}

fun hashOf(s: Slot<*, *>) = when (s) { is Leaf -> s.hash; is Collision -> s.hash; is Branch -> error("no hash") }

// Two slots whose hashes differ: build branches until their 5-bit chunks part ways.
fun <K, V> split(a: Slot<K, V>, b: Leaf<K, V>, shift: Int): Branch<K, V> {
    val ia = index(hashOf(a), shift)
    val ib = index(b.hash, shift)
    if (ia == ib) return Branch(1 shl ia, arrayOf(split(a, b, shift + 5)))
    val pair: Array<Slot<K, V>> = if (ia < ib) arrayOf(a, b) else arrayOf(b, a)
    return Branch((1 shl ia) or (1 shl ib), pair)
}

// Returns a NEW branch. Only the branches on the path are copied; every other slot is shared.
fun <K, V> put(node: Branch<K, V>, key: K, value: V, shift: Int = 0, h: Int = key.hashCode()): Branch<K, V> {
    val bit = 1 shl index(h, shift)
    val pos = position(node.bitmap, bit)
    if (node.bitmap and bit == 0) {                                                // free slot: insert a leaf
        val slots = node.slots.toMutableList().apply { add(pos, Leaf(h, key, value)) }.toTypedArray()
        return Branch(node.bitmap or bit, slots)
    }
    val updated: Slot<K, V> = when (val s = node.slots[pos]) {
        is Leaf -> when {
            s.key == key -> Leaf(h, key, value)                                    // replace the value
            s.hash == h -> Collision(h, listOf(s.key to s.value, key to value))   // equal hashes, different keys
            else -> split(s, Leaf(h, key, value), shift + 5)
        }
        is Collision ->
            if (s.hash == h) Collision(h, s.entries.filter { it.first != key } + (key to value))
            else split(s, Leaf(h, key, value), shift + 5)
        is Branch -> put(s, key, value, shift + 5, h)
    }
    return Branch(node.bitmap, node.slots.copyOf().also { it[pos] = updated })
}

fun <K, V> empty() = Branch<K, V>(0, arrayOf())

fun branches(s: Slot<*, *>, into: MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())): MutableSet<Any> {
    if (s is Branch) { into += s; s.slots.forEach { branches(it, into) } }
    return into
}
fun maxDepth(s: Slot<*, *>): Int = if (s is Branch) 1 + (s.slots.maxOfOrNull { maxDepth(it) } ?: 0) else 0

fun main() {
    // 1. The bitmap: Int keys hash to themselves, so 1, 4, 5 and 7 land in root slots 1, 4, 5, 7.
    var small = empty<Int, String>()
    for (k in listOf(7, 1, 5, 4)) small = put(small, k, "v$k")
    println("root bitmap ${Integer.toBinaryString(small.bitmap)}, array size ${small.slots.size}")
    for (k in listOf(1, 4, 5, 7)) println("  key $k: bit $k -> array position ${position(small.bitmap, 1 shl k)}")

    // 2. Equal hashes: "Aa" and "BB" both hash to 2112.
    val c = put(put(empty<String, Int>(), "Aa", 1), "BB", 2)
    println("\"Aa\".hashCode()=${"Aa".hashCode()} \"BB\".hashCode()=${"BB".hashCode()} -> Aa=${get(c, "Aa")} BB=${get(c, "BB")}")

    // 3. A million keys, then one more: how much is copied?
    var v1 = empty<String, Int>()
    for (i in 0 until 1_000_000) v1 = put(v1, "k$i", i)
    val v2 = put(v1, "new", -1)
    val old = branches(v1)
    val fresh = branches(v2)
    println("1,000,000 keys: ${old.size} branches, max depth ${maxDepth(v1)}")
    println("one put copied ${fresh.count { it !in old }} branches and shares ${fresh.count { it in old }}")
    println("v1[\"new\"]=${get(v1, "new")}  v2[\"new\"]=${get(v2, "new")}  v2[\"k42\"]=${get(v2, "k42")}")
}
