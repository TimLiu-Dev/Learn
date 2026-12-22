package mocks.m02

/**
 * M02 Android Senior Starter (L5) — audit points:
 * - Always rethrow CancellationException in suspend catch blocks.
 * - Classify 2xx (SYNCED), 409 (CONFLICT), 429/5xx (RETRY), other 4xx (PERMANENT_FAIL).
 * - Attach clientOpId idempotency key to every mutation so retries never duplicate server state.
 */
enum class SyncStatus { PENDING, IN_FLIGHT, SYNCED, CONFLICT, RETRY, PERMANENT_FAIL }

data class PendingOp(val clientOpId: String, val payload: String, val baseVersion: Int)

fun classifyHttpStatus(statusCode: Int): SyncStatus = when {
    statusCode in 200..299 -> SyncStatus.SYNCED
    statusCode == 409 -> SyncStatus.CONFLICT
    statusCode == 429 || statusCode >= 500 -> SyncStatus.RETRY
    else -> SyncStatus.PERMANENT_FAIL
}
