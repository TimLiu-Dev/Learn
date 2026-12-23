package backend

class OverloadedException : RuntimeException("Too many calls in progress")

/** At most [maxConcurrent] calls at once. Others wait up to [maxWaitMs], then fail. */
class Bulkhead(private val maxConcurrent: Int, private val maxWaitMs: Long) {
    fun <T> call(block: () -> T): T {
        return block() // TODO: limit it, and never lose a permit when block throws
    }
}
