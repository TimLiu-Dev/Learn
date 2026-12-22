package ledgerflow.android

/**
 * Android Kotlin/Compose starter contract for LedgerFlow's offline-first audit & retry client.
 * Wire into Room DAO + WorkManager + Retrofit OkHttp interceptor adding `Idempotency-Key` header.
 */
data class TransferAuditRow(
    val txKey: String,
    val fromAccount: String,
    val toAccount: String,
    val amountCents: Long,
    val createdAtMs: Long,
    val status: String // PENDING | SYNCED | CONFLICT | FAILED
)

data class AuditFeedUiState(
    val rows: List<TransferAuditRow> = emptyList(),
    val isRefreshing: Boolean = false,
    val nextCursor: Pair<Long, String>? = null,
    val errorBanner: String? = null
)
