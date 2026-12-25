package ondevice

/** Stands in for GenAiException with ErrorCode.BUSY. */
class BusyException : Exception("model service is busy")

/**
 * Lesson L05. Runs [block]. When it throws [BusyException], waits and tries again.
 *
 * - The wait starts at [firstDelayMs] and doubles each time.
 * - After [maxRetries] retries, the last BusyException goes to the caller.
 * - Any other exception goes to the caller at once. That includes CancellationException:
 *   swallowing it would keep the model running after the user pressed Stop.
 */
suspend fun <T> retryWhenBusy(maxRetries: Int, firstDelayMs: Long, block: suspend () -> T): T =
    TODO("Lesson L05")
