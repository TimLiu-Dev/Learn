package backend

import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

class OverloadedException : RuntimeException("Too many calls in progress")

/** At most [maxConcurrent] calls at once. Others wait up to [maxWaitMs], then fail. */
class Bulkhead(maxConcurrent: Int, private val maxWaitMs: Long) {
    private val permits = Semaphore(maxConcurrent, true)

    fun <T> call(block: () -> T): T {
        if (!permits.tryAcquire(maxWaitMs, TimeUnit.MILLISECONDS)) throw OverloadedException()
        try { return block() } finally { permits.release() }
    }
}
