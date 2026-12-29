package ledgerflow.android

/**
 * Android Kotlin/Compose Offline-First Contract for LedgerFlow (Layer 1).
 *
 * Key 2027 Senior Android Design Invariants:
 * 1. Room DB is the Single Source of Truth (UI collects immutable AuditFeedUiState via collectAsStateWithLifecycle).
 * 2. SavedStateHandle stores ONLY lightweight filter/selection primitives (<50 KB, safe under 1 MB Binder limit).
 * 3. Auth tokens live in Jetpack DataStore encrypted via Google Tink AeadSerializer (Android Keystore-backed).
 * 4. Offline retries enqueue into Room Outbox and flush via WorkManager sending `Idempotency-Key: txKey`.
 */
data class TransferAuditRow(
    val txKey: String,
    val tenantId: String,
    val fromAccount: String,
    val toAccount: String,
    val amountCents: Long,
    val createdAtMs: Long,
    val status: SyncBadge // PENDING_OUTBOX | SYNCED | CONFLICT_409 | FAILED_PERMANENT
)

enum class SyncBadge { PENDING_OUTBOX, SYNCED, CONFLICT_409, FAILED_PERMANENT }

data class CompositeCursor(val createdAtMs: Long, val txKey: String)

data class AuditFeedUiState(
    val rows: List<TransferAuditRow> = emptyList(),
    val selectedStatusFilter: SyncBadge? = null, // Persist enum name in SavedStateHandle across process death
    val isRefreshing: Boolean = false,
    val isAppendingPage: Boolean = false,
    val nextCursor: CompositeCursor? = null,
    val transientErrorId: String? = null
)
