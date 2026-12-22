window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0009'] = {
  starter: String.raw`
enum class EvictReason { CAPACITY, EXPIRED }

// Build the linked list yourself: interviewers usually rule out LinkedHashMap.
// get and put are O(1). Both count as a use. now >= expiresAt means expired.
class LruCache<K : Any, V : Any>(
    private val capacity: Int, // IllegalArgumentException unless positive
    private val onEvict: (K, V, EvictReason) -> Unit = { _, _, _ -> },
) {
    val size: Int get() = TODO()
    fun get(key: K, now: Long = 0): V? = TODO()
    // put: replacing a key updates value and TTL and never evicts another entry
    fun put(key: K, value: V, ttlMs: Long? = null, now: Long = 0) { TODO() }
}
`,
  solution: String.raw`
enum class EvictReason { CAPACITY, EXPIRED }

class LruCache<K : Any, V : Any>(
    private val capacity: Int,
    private val onEvict: (K, V, EvictReason) -> Unit = { _, _, _ -> },
) {
    private class Node<K, V>(val key: K?, var value: V?, var expiresAt: Long?) {
        lateinit var prev: Node<K, V>
        lateinit var next: Node<K, V>
    }

    private val map = HashMap<K, Node<K, V>>()
    private val head = Node<K, V>(null, null, null) // sentinel: most recent side
    private val tail = Node<K, V>(null, null, null) // sentinel: least recent side

    init {
        require(capacity > 0) { "Capacity must be positive" }
        head.next = tail
        tail.prev = head
    }

    val size: Int get() = map.size

    fun get(key: K, now: Long = 0): V? {
        val node = map[key] ?: return null
        val expiry = node.expiresAt
        if (expiry != null && now >= expiry) {
            remove(node, EvictReason.EXPIRED)
            return null
        }
        unlink(node)
        linkFirst(node)
        return node.value
    }

    fun put(key: K, value: V, ttlMs: Long? = null, now: Long = 0) {
        val expiresAt = ttlMs?.let { now + it }
        val existing = map[key]
        if (existing != null) {
            existing.value = value
            existing.expiresAt = expiresAt
            unlink(existing)
            linkFirst(existing)
            return
        }
        if (map.size == capacity) remove(tail.prev, EvictReason.CAPACITY)
        val node = Node(key, value, expiresAt)
        map[key] = node
        linkFirst(node)
    }

    private fun remove(node: Node<K, V>, reason: EvictReason) {
        unlink(node)
        map.remove(node.key!!)
        onEvict(node.key, node.value!!, reason)
    }

    private fun unlink(node: Node<K, V>) {
        node.prev.next = node.next
        node.next.prev = node.prev
    }

    private fun linkFirst(node: Node<K, V>) {
        node.prev = head
        node.next = head.next
        head.next.prev = node
        head.next = node
    }
}
`,
  tests: String.raw`
fun main() {
    test("The least recently used entry is evicted") {
        val gone = mutableListOf<String>()
        val c = LruCache<String, Int>(2, { k, _, r -> gone += "$k:$r" })
        c.put("a", 1); c.put("b", 2)
        expectEquals(1, c.get("a"))
        c.put("c", 3)
        expectEquals(listOf(1, null, 3), listOf("a", "b", "c").map { c.get(it) })
        expectEquals(listOf("b:CAPACITY"), gone)
    }
    test("Replacing a key refreshes it without evicting") {
        val c = LruCache<String, Int>(2)
        c.put("x", 1); c.put("y", 2); c.put("x", 9)
        expectEquals(2, c.size)
        c.put("z", 3)
        expectEquals(null, c.get("y"))
        expectEquals(9, c.get("x"))
    }
    test("Entries expire at the exact boundary") {
        val gone = mutableListOf<String>()
        val c = LruCache<String, Int>(2, { k, _, r -> gone += "$k:$r" })
        c.put("t", 7, ttlMs = 500, now = 1000)
        expectEquals(7, c.get("t", 1499))
        expectEquals(null, c.get("t", 1500))
        expectEquals(0, c.size)
        expectEquals(listOf("t:EXPIRED"), gone)
    }
    test("Capacity one works") {
        val c = LruCache<Int, Int>(1)
        repeat(5) { c.put(it, it) }
        expectEquals(null, c.get(3)); expectEquals(4, c.get(4))
    }
    test("Zero capacity is rejected") {
        expectThrows<IllegalArgumentException>("capacity 0") { LruCache<Int, Int>(0) }
    }
}
`
};
