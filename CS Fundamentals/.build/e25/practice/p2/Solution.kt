class OrSet(private val replica: String) {
    private var counter = 0
    val adds = mutableMapOf<String, MutableSet<String>>()     // element -> its tags
    val tombstones = mutableSetOf<String>()                    // removed tags

    fun add(e: String) { adds.getOrPut(e) { mutableSetOf() } += "$replica:${++counter}" }
    fun remove(e: String) { tombstones += adds[e].orEmpty() }
    fun contains(e: String) = adds[e].orEmpty().any { it !in tombstones }
    fun merge(o: OrSet) {
        for ((e, tags) in o.adds) adds.getOrPut(e) { mutableSetOf() } += tags
        tombstones += o.tombstones
    }
}
