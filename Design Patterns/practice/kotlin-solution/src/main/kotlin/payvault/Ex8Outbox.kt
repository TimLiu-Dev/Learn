package payvault

import java.io.IOException

// Exercise 8 - Lesson 21: replay queued transfers without paying twice
enum class RowState { PENDING, SENT, REJECTED }
data class OutboxRow(val idempotencyKey: String, val cents: Long, val state: RowState = RowState.PENDING)

interface OutboxStore {
    suspend fun pending(): List<OutboxRow>
    suspend fun mark(key: String, state: RowState)
}
fun interface TransferApi { suspend fun post(key: String, cents: Long): Int } // returns the HTTP status

enum class FlushResult { DONE, RETRY_LATER }

// 2xx -> SENT. 408, 429, 5xx or IOException -> stop and RETRY_LATER, leave the row PENDING.
// Any other status can never succeed -> REJECTED, continue with the next row.
suspend fun flush(store: OutboxStore, api: TransferApi): FlushResult {
    for (row in store.pending()) {
        val status = try {
            api.post(row.idempotencyKey, row.cents)
        } catch (e: IOException) {
            return FlushResult.RETRY_LATER
        }
        when {
            status in 200..299 -> store.mark(row.idempotencyKey, RowState.SENT)
            status == 408 || status == 429 || status >= 500 -> return FlushResult.RETRY_LATER
            else -> store.mark(row.idempotencyKey, RowState.REJECTED)
        }
    }
    return FlushResult.DONE
}
