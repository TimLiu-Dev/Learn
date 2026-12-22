package ledgerflow.backend

/**
 * Side-by-side Kotlin snippet equivalents for LedgerFlow's Java Spring Boot core.
 */
data class TransferCommandKt(
    val tenantId: String,
    val idempotencyKey: String,
    val fromAccount: String,
    val toAccount: String,
    val amountCents: Long
)

data class TransferResultKt(
    val ok: Boolean,
    val replayed: Boolean,
    val reason: String,
    val amountCents: Long
)
