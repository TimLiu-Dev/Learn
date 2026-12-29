package mocks.m02

/**
 * M02 Android Companion Starter (Senior L5) — Background Sync Engine & Conflict Resolution
 *
 * Intentionally contains the 4 planted AI-generated defects from Mock M02 (NO SPOILERS):
 *  - Defect A: Broad catch(e: Exception) swallows CancellationException.
 *  - Defect B: Retries permanent 400 validation errors forever instead of classifying 2xx / 409 / 429+5xx / 4xx.
 *  - Defect C: Aborts the entire batch when item #1 fails instead of recording per-op status transitions.
 *  - Defect D: Sends mutations without clientOpId idempotency key or baseVersion conflict tracking.
 */
enum class OpStatus { PENDING, IN_FLIGHT, SYNCED, CONFLICT, RETRY, PERMANENT_FAIL }

data class QueuedMutation(
    val clientOpId: String,
    val noteId: String,
    val payload: String,
    val baseVersion: Int,
    val status: OpStatus = OpStatus.PENDING
)

data class HttpResponse(val statusCode: Int, val serverVersion: Int? = null)

fun interface MutationApi {
    fun upload(op: QueuedMutation): HttpResponse
}

class BuggySyncBatchRunner(private val api: MutationApi) {
    fun runBatch(pending: List<QueuedMutation>): List<QueuedMutation> {
        return try {
            pending.map { op ->
                val res = api.upload(op)
                if (res.statusCode == 200) {
                    op.copy(status = OpStatus.SYNCED)
                } else {
                    // PLANTED BUG: treats 400, 409, and 503 identically and throws to abort remaining items!
                    throw IllegalStateException("Upload failed with status=${res.statusCode}")
                }
            }
        } catch (e: Exception) {
            // PLANTED BUG: swallows CancellationException and marks permanent 4xx errors for infinite retry!
            pending.map { it.copy(status = OpStatus.RETRY) }
        }
    }
}
