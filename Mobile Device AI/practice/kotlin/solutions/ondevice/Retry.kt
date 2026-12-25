package ondevice

import kotlinx.coroutines.delay

class BusyException : Exception("model service is busy")

suspend fun <T> retryWhenBusy(maxRetries: Int, firstDelayMs: Long, block: suspend () -> T): T {
    var wait = firstDelayMs
    repeat(maxRetries) {
        try {
            return block()
        } catch (e: BusyException) {
            delay(wait)
            wait *= 2
        }
    }
    return block()
}
