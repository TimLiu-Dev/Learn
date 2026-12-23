package drills

/**
 * A cache that cannot grow without limit.
 *  - Holds at most maxBytes in total. Evict the least recently USED entries first.
 *  - get() counts as use. Replacing a key must not count its old size.
 *  - A value bigger than maxBytes is not stored, and any older value for that key is removed.
 */
class ByteBudgetCache(private val maxBytes: Int) {
    val sizeInBytes: Int get() = TODO("Lesson 40")
    fun put(key: String, value: ByteArray) { TODO("Lesson 40") }
    fun get(key: String): ByteArray? = TODO("Lesson 40")
}
