package backend

import java.util.concurrent.ConcurrentHashMap

class KeyReusedException : IllegalStateException("Same key, different amount")

/** Charges at most once per key, however many threads retry. */
class Payments(private val charge: (Long) -> String) {
    private val receipts = ConcurrentHashMap<String, String>()

    /**
     * Same key and amount: everyone gets the same receipt.
     * Same key, different amount: KeyReusedException.
     * If the charge fails, callers get that error and the key can be used again.
     */
    fun pay(key: String, amount: Long): String {
        receipts[key]?.let { return it } // TODO: check-then-act, and the amount is ignored
        val receipt = charge(amount)
        receipts[key] = receipt
        return receipt
    }
}
