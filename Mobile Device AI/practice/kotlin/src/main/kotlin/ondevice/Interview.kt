package ondevice

import kotlinx.coroutines.flow.Flow

/**
 * Lesson L15, exercise 1 (15 minutes). Search while the user types.
 * - Wait until the text did not change for 300 ms.
 * - Ignore blank text, and text that is the same as the last search.
 * - When a new text arrives, cancel the search that still runs.
 */
fun <T> searchAsYouType(texts: Flow<String>, search: suspend (String) -> T): Flow<T> = TODO("Lesson L15")

/**
 * Lesson L15, exercise 2 (20 minutes). Runs [transform] on all items at the same time, but never
 * on more than [limit] at once. The results are in the order of the items. If one fails, cancel
 * the others and throw its exception.
 */
suspend fun <A, B> mapParallel(items: List<A>, limit: Int, transform: suspend (A) -> B): List<B> =
    TODO("Lesson L15")

/**
 * Lesson L15, exercise 3 (20 minutes). Keeps the [capacity] entries that were used last.
 * get() and put() both count as use. Both must be fast, so do not search through a list.
 */
class LruCache<K, V>(private val capacity: Int) {
    fun get(key: K): V? = TODO("Lesson L15")
    fun put(key: K, value: V): Unit = TODO("Lesson L15")
}
