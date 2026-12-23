package backend

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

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
    private class Entry<T>(val value: T, val at: Long)

    private val lock = Any()
    private var entry: Entry<T>? = null
    private var inFlight: CompletableDeferred<T>? = null

    suspend fun get(): T {
        val (cached, running) = synchronized(lock) {
            val e = entry
            if (e != null && now() - e.at < softMs) return e.value
            e to (inFlight ?: startLoad())
        }
        return cached?.value ?: running.await()
    }

    /** Runs in [scope], so a caller that gives up does not cancel it for the others. */
    private fun startLoad(): CompletableDeferred<T> {
        val result = CompletableDeferred<T>()
        inFlight = result
        scope.launch {
            try {
                val value = load()
                synchronized(lock) { entry = Entry(value, now()); inFlight = null }
                result.complete(value)
            } catch (e: Exception) {
                synchronized(lock) { inFlight = null }
                result.completeExceptionally(e)
                if (e is CancellationException) throw e
            }
        }
        return result
    }
}
