class OrSet(private val replica: String) {
    private var counter = 0
    val adds = mutableMapOf<String, MutableSet<String>>()     // element -> its tags
    val tombstones = mutableSetOf<String>()                    // removed tags

    fun add(e: String): Unit = TODO("a new tag \"$replica:${counter + 1}\" for e")
    fun remove(e: String): Unit = TODO("tombstone every tag of e seen here")
    fun contains(e: String): Boolean = TODO("some tag of e is not a tombstone")
    fun merge(o: OrSet): Unit = TODO("union of tags per element, union of tombstones")
}
