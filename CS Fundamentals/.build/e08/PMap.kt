import java.util.Random

// A persistent hash map (HAMT-lite). Every update returns a new PMap; old ones never change.
class PMap<K : Any, V : Any> private constructor(private val root: Branch<K, V>, val size: Int) {
    private sealed interface Slot<K, V>
    private class Leaf<K, V>(val hash: Int, val key: K, val value: V) : Slot<K, V>
    private class Collision<K, V>(val hash: Int, val entries: List<Pair<K, V>>) : Slot<K, V>
    private class Branch<K, V>(val bitmap: Int, val slots: Array<Slot<K, V>>) : Slot<K, V>

    companion object {
        fun <K : Any, V : Any> empty(): PMap<K, V> = PMap(Branch(0, arrayOf()), 0)
        private fun index(hash: Int, shift: Int) = (hash ushr shift) and 31
        private fun position(bitmap: Int, bit: Int) = Integer.bitCount(bitmap and (bit - 1))
    }

    operator fun get(key: K): V? {
        val h = key.hashCode()
        var node = root
        var shift = 0
        while (true) {
            val bit = 1 shl index(h, shift)
            if (node.bitmap and bit == 0) return null
            when (val s = node.slots[position(node.bitmap, bit)]) {
                is Leaf -> return if (s.key == key) s.value else null
                is Collision -> return s.entries.firstOrNull { it.first == key }?.second
                is Branch -> { node = s; shift += 5 }
            }
        }
    }

    fun containsKey(key: K) = get(key) != null              // values are never null here

    fun put(key: K, value: V): PMap<K, V> =
        PMap(put(root, key, value, 0, key.hashCode()), if (containsKey(key)) size else size + 1)

    fun remove(key: K): PMap<K, V> {
        if (!containsKey(key)) return this                   // nothing to remove: share the whole map
        val newRoot = remove(root, key, 0, key.hashCode()) as Branch?    // the root never collapses into a leaf
        return PMap(newRoot ?: Branch(0, arrayOf()), size - 1)
    }

    private fun hashOf(s: Slot<K, V>) = when (s) { is Leaf -> s.hash; is Collision -> s.hash; is Branch -> error("no hash") }

    private fun split(a: Slot<K, V>, b: Leaf<K, V>, shift: Int): Branch<K, V> {
        val ia = index(hashOf(a), shift)
        val ib = index(b.hash, shift)
        if (ia == ib) return Branch(1 shl ia, arrayOf(split(a, b, shift + 5)))
        return Branch((1 shl ia) or (1 shl ib), if (ia < ib) arrayOf(a, b) else arrayOf(b, a))
    }

    private fun put(node: Branch<K, V>, key: K, value: V, shift: Int, h: Int): Branch<K, V> {
        val bit = 1 shl index(h, shift)
        val pos = position(node.bitmap, bit)
        if (node.bitmap and bit == 0) {
            val slots = node.slots.toMutableList().apply { add(pos, Leaf(h, key, value)) }.toTypedArray()
            return Branch(node.bitmap or bit, slots)
        }
        val updated: Slot<K, V> = when (val s = node.slots[pos]) {
            is Leaf -> when {
                s.key == key -> Leaf(h, key, value)
                s.hash == h -> Collision(h, listOf(s.key to s.value, key to value))
                else -> split(s, Leaf(h, key, value), shift + 5)
            }
            is Collision ->
                if (s.hash == h) Collision(h, s.entries.filter { it.first != key } + (key to value))
                else split(s, Leaf(h, key, value), shift + 5)
            is Branch -> put(s, key, value, shift + 5, h)
        }
        return Branch(node.bitmap, node.slots.copyOf().also { it[pos] = updated })
    }

    // Returns the new slot for this subtree, or null if it became empty. The key is known to be present.
    private fun remove(node: Branch<K, V>, key: K, shift: Int, h: Int): Slot<K, V>? {
        val bit = 1 shl index(h, shift)
        val pos = position(node.bitmap, bit)
        val replacement: Slot<K, V>? = when (val s = node.slots[pos]) {
            is Leaf -> null
            is Collision -> {
                val rest = s.entries.filter { it.first != key }
                if (rest.size == 1) Leaf(h, rest[0].first, rest[0].second) else Collision(h, rest)
            }
            is Branch -> remove(s, key, shift + 5, h)
        }
        val slots: Array<Slot<K, V>> =
            if (replacement == null) node.slots.toMutableList().apply { removeAt(pos) }.toTypedArray()
            else node.slots.copyOf().also { it[pos] = replacement }
        val bitmap = if (replacement == null) node.bitmap and bit.inv() else node.bitmap
        if (slots.isEmpty()) return null
        if (shift > 0 && slots.size == 1 && slots[0] !is Branch) return slots[0]   // collapse a lone leaf upward
        return Branch(bitmap, slots)
    }

    /** Structural checks: each bitmap matches its array, no empty or single-leaf branches below the root. */
    fun verify() {
        fun walk(b: Branch<K, V>, isRoot: Boolean): Int {
            check(Integer.bitCount(b.bitmap) == b.slots.size) { "bitmap and array disagree" }
            check(isRoot || b.slots.size > 1 || b.slots[0] is Branch) { "a branch that should have collapsed" }
            return b.slots.sumOf { s ->
                when (s) {
                    is Leaf -> 1
                    is Collision -> { check(s.entries.size >= 2 && s.entries.all { it.first.hashCode() == s.hash }); s.entries.size }
                    is Branch -> walk(s, false)
                }
            }
        }
        check(walk(root, true) == size) { "size is wrong" }
    }
}

// Differential test against java.util.HashMap, plus "old versions never change".
fun main() {
    val rnd = Random(2026)
    val keys = List(2_000) { "k$it" } + listOf("Aa", "BB", "AaAa", "AaBB", "BBAa", "BBBB")   // equal-hash families
    var mine = PMap.empty<String, Int>()
    val ref = HashMap<String, Int>()
    val snapshots = mutableListOf<Pair<PMap<String, Int>, Map<String, Int>>>()
    val ops = 100_000
    for (i in 1..ops) {
        val k = keys[rnd.nextInt(keys.size)]
        when (rnd.nextInt(3)) {
            0 -> { mine = mine.put(k, i); ref[k] = i }
            1 -> { mine = mine.remove(k); ref.remove(k) }
            else -> check(mine[k] == ref[k]) { "get($k) differs at op $i" }
        }
        check(mine.size == ref.size) { "size differs at op $i" }
        if (i % 1_000 == 0) { mine.verify(); snapshots += mine to HashMap(ref) }
    }
    for ((old, copy) in snapshots) {
        check(old.size == copy.size && keys.all { old[it] == copy[it] }) { "an old version changed" }
    }
    println("$ops random ops agree with HashMap; final size ${mine.size}")
    println("${snapshots.size} saved versions are all unchanged")
}
