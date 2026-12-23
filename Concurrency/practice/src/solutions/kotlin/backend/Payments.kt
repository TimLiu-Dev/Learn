package backend

import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.ConcurrentHashMap

class KeyReusedException : IllegalStateException("Same key, different amount")

/** Charges at most once per key, however many threads retry. */
class Payments(private val charge: (Long) -> String) {
    private class Entry(val amount: Long) { val receipt = CompletableFuture<String>() }

    private val byKey = ConcurrentHashMap<String, Entry>()

    /**
     * Same key and amount: everyone gets the same receipt.
     * Same key, different amount: KeyReusedException.
     * If the charge fails, callers get that error and the key can be used again.
     */
    fun pay(key: String, amount: Long): String {
        val mine = Entry(amount)
        val existing = byKey.putIfAbsent(key, mine) // one atomic claim decides the winner
        if (existing != null) {
            if (existing.amount != amount) throw KeyReusedException()
            return try { existing.receipt.join() } catch (e: CompletionException) { throw e.cause ?: e }
        }
        try {
            return charge(amount).also { mine.receipt.complete(it) }
        } catch (e: Exception) {
            byKey.remove(key, mine)
            mine.receipt.completeExceptionally(e)
            throw e
        }
    }
}
