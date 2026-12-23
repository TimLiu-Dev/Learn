package payvault

import kotlinx.coroutines.delay
import java.io.IOException

// Exercise 3 - Lesson 09: stack behaviour around any PaymentGateway
class Retrying(
    private val inner: PaymentGateway,
    private val attempts: Int,
    private val backoffMs: (attempt: Int) -> Long,
) : PaymentGateway {
    // Retry only IOException, wait backoffMs(attempt) between tries, and always send the SAME key
    override suspend fun charge(key: String, cents: Long): Receipt {
        repeat(attempts - 1) { attempt ->
            try {
                return inner.charge(key, cents)
            } catch (e: IOException) {
                delay(backoffMs(attempt))
            }
        }
        return inner.charge(key, cents)
    }
}

class Metered(private val inner: PaymentGateway, private val count: (String) -> Unit) : PaymentGateway {
    // count("ok") after success, count("error") after a failure, and let the exception through
    override suspend fun charge(key: String, cents: Long): Receipt {
        val receipt = try {
            inner.charge(key, cents)
        } catch (e: Exception) {
            count("error")
            throw e
        }
        count("ok")
        return receipt
    }
}
