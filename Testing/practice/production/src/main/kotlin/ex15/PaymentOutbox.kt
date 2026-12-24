package ex15

import java.io.IOException

interface PaymentApi {
    /**
     * The server charges each key once. A second call with the same key changes nothing.
     * IOException means "no answer": the server may or may not have charged.
     */
    fun charge(idempotencyKey: String, amountCents: Int)
}

/** Keeps payments made while offline and sends them in order when [flush] is called. */
class PaymentOutbox(private val api: PaymentApi, private val newKey: () -> String) {

    private class Entry(val amountCents: Int, var key: String? = null)

    private val waiting = ArrayDeque<Entry>()

    val waitingCount: Int get() = waiting.size

    fun add(amountCents: Int) {
        waiting.addLast(Entry(amountCents))
    }

    /** Sends what it can and returns how many were confirmed. Stops at the first IOException. */
    fun flush(): Int {
        var confirmed = 0
        while (waiting.isNotEmpty()) {
            val entry = waiting.first()
            // The key is made once and kept: a retry must look like the same payment to the server.
            val key = entry.key ?: newKey().also { entry.key = it }
            try {
                api.charge(key, entry.amountCents)
            } catch (e: IOException) {
                return confirmed
            }
            waiting.removeFirst()
            confirmed++
        }
        return confirmed
    }
}
