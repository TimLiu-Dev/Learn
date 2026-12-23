package mobile

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Shares downloads, limits them, caches results, and stops work nobody is waiting for. */
class ImageLoader(
    parent: CoroutineScope,
    maxDownloads: Int,
    private val cacheSize: Int,
    private val download: suspend (String) -> String,
) {
    private class Shared(val job: Deferred<String>) { var waiters = 0 }

    // A supervisor: one failed download must not cancel the others.
    private val scope = parent + SupervisorJob(parent.coroutineContext.job)
    private val permits = Semaphore(maxDownloads)
    private val lock = Any() // guards the two maps; never held while suspended
    private val inFlight = HashMap<String, Shared>()
    private val cache = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, String>) = size > cacheSize
    }

    suspend fun load(url: String): String {
        val shared = synchronized(lock) {
            cache[url]?.let { return it }
            inFlight.getOrPut(url) {
                Shared(scope.async(start = CoroutineStart.LAZY) { permits.withPermit { download(url) } })
            }.also { it.waiters++ }
        }
        try {
            return shared.job.await().also { synchronized(lock) { cache[url] = it } }
        } finally {
            synchronized(lock) {
                if (--shared.waiters == 0) {
                    inFlight.remove(url, shared)
                    shared.job.cancel() // does nothing if it already finished
                }
            }
        }
    }
}
