package ondevice

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
fun <T> searchAsYouType(texts: Flow<String>, search: suspend (String) -> T): Flow<T> =
    texts.debounce(300).filter { it.isNotBlank() }.distinctUntilChanged().mapLatest(search)

suspend fun <A, B> mapParallel(items: List<A>, limit: Int, transform: suspend (A) -> B): List<B> =
    coroutineScope { // one failure cancels all others
        val gate = Semaphore(limit)
        items.map { async { gate.withPermit { transform(it) } } }.awaitAll()
    }

class LruCache<K, V>(private val capacity: Int) {
    // accessOrder = true: every get and put moves the entry to the end.
    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>) = size > capacity
    }

    fun get(key: K): V? = map[key]
    fun put(key: K, value: V) {
        map[key] = value
    }
}
