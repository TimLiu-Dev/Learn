package backend

import kotlinx.coroutines.CoroutineScope

/**
 * One popular value. The first callers share one load. Older than [softMs]: callers get the old value
 * at once, and one refresh runs in [scope]. A failed refresh keeps the old value.
 */
class HotCache<T : Any>(
    private val scope: CoroutineScope,
    private val softMs: Long,
    private val now: () -> Long,
    private val load: suspend () -> T,
) {
    private var value: T? = null
    private var loadedAt = 0L

    suspend fun get(): T {
        // TODO: everyone loads at the same time, and everyone waits
        val old = value
        if (old != null && now() - loadedAt < softMs) return old
        return load().also { value = it; loadedAt = now() }
    }
}
