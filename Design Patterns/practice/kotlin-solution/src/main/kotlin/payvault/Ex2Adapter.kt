package payvault

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Exercise 2 - Lesson 07: turn a callback SDK into a suspend function of your own
interface CardSdk {
    interface Callback { fun onSuccess(id: String); fun onError(cause: Throwable) }
    interface Call { fun cancel() }
    fun pay(cents: Long, callback: Callback): Call
}

data class Receipt(val id: String)
fun interface PaymentGateway { suspend fun charge(key: String, cents: Long): Receipt }

class CardSdkAdapter(private val sdk: CardSdk) : PaymentGateway {
    // Must also cancel the SDK call when the coroutine is cancelled
    override suspend fun charge(key: String, cents: Long): Receipt =
        suspendCancellableCoroutine { cont ->
            val call = sdk.pay(cents, object : CardSdk.Callback {
                override fun onSuccess(id: String) = cont.resume(Receipt(id))
                override fun onError(cause: Throwable) = cont.resumeWithException(cause)
            })
            cont.invokeOnCancellation { call.cancel() }
        }
}
