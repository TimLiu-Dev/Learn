package ledger

import kotlinx.serialization.Serializable

/** Money is always a Long count of minor units (cents). */
const val MAX_AMOUNT = 1_000_000_000_000_000L                  // 10^15 minor units

@Serializable
data class Account(val id: Long, val owner: String, val currency: String, val balance: Long)

data class NewAccount(val owner: String, val currency: String, val openingBalance: Long)

@Serializable
data class Transfer(val id: Long, val from: Long, val to: Long, val amount: Long, val currency: String, val memo: String?)

/** What a client asked for. Two requests are "the same" when their fingerprints are equal. */
data class TransferRequest(val from: Long, val to: Long, val amount: Long, val memo: String?) {
    // Parsed values, not raw bytes: whitespace and key order don't change the meaning.
    val fingerprint: String get() = "$from|$to|$amount|${memo?.let { "m:$it" } ?: ""}"
}

@Serializable
data class Page(val items: List<Transfer>, val next: String?)

@Serializable
data class Audit(val totals: Map<String, Long>, val transfers: Long)

@Serializable
data class Health(val status: String, val schemaVersion: Int, val migrations: List<String>)

/** Every way a transfer can end. The HTTP layer maps each one to a status code. */
sealed interface TransferResult {
    data class Done(val transfer: Transfer, val replayed: Boolean) : TransferResult
    data class InsufficientFunds(val balance: Long) : TransferResult
    data class UnknownAccount(val field: String, val id: Long) : TransferResult
    data class CurrencyMismatch(val fromCurrency: String, val toCurrency: String) : TransferResult
    data object KeyReused : TransferResult
}
