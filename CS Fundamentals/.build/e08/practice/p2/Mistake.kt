sealed interface Slot<K, V>
class Leaf<K, V>(val hash: Int, val key: K, val value: V) : Slot<K, V>
class Collision<K, V>(val hash: Int, val entries: List<Pair<K, V>>) : Slot<K, V>
class Branch<K, V>(val bitmap: Int, val slots: Array<Slot<K, V>>) : Slot<K, V>

fun index(hash: Int, shift: Int) = (hash ushr shift) and 31

fun <K, V> get(root: Branch<K, V>, key: K): V? {
    val h = key.hashCode()
    var node = root
    var shift = 0
    while (true) {
        val bit = 1 shl index(h, shift)
        if (node.bitmap and bit == 0) return null                           // nothing stored there
        // BUG: uses the 0..31 index as the array position
        when (val s = node.slots[index(h, shift).coerceAtMost(node.slots.size - 1)]) {
            is Leaf -> return if (s.key == key) s.value else null           // same slot, maybe another key
            is Collision -> return s.entries.firstOrNull { it.first == key }?.second
            is Branch -> { node = s; shift += 5 }                           // next 5 bits, one level down
        }
    }
}

// ---- given: persistent put (path copying) ----
fun hashOf(s: Slot<*, *>) = when (s) { is Leaf -> s.hash; is Collision -> s.hash; is Branch -> error("no hash") }

fun <K, V> split(a: Slot<K, V>, b: Leaf<K, V>, shift: Int): Branch<K, V> {
    val ia = index(hashOf(a), shift)
    val ib = index(b.hash, shift)
    if (ia == ib) return Branch(1 shl ia, arrayOf(split(a, b, shift + 5)))
    return Branch((1 shl ia) or (1 shl ib), if (ia < ib) arrayOf(a, b) else arrayOf(b, a))
}

fun <K, V> put(node: Branch<K, V>, key: K, value: V, shift: Int = 0, h: Int = key.hashCode()): Branch<K, V> {
    val bit = 1 shl index(h, shift)
    val pos = Integer.bitCount(node.bitmap and (bit - 1))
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

fun <K, V> empty() = Branch<K, V>(0, arrayOf())
