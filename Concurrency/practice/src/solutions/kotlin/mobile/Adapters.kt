package mobile

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** An old-style API you cannot change. */
interface LegacyCall {
    fun enqueue(onResult: (String) -> Unit, onError: (Exception) -> Unit)
    fun cancel()
}

interface Sensor {
    fun register(listener: (Int) -> Unit)
    fun unregister(listener: (Int) -> Unit)
}

/** One result. Cancelling the coroutine cancels the call. */
suspend fun LegacyCall.await(): String = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue({ cont.resume(it) }, { cont.resumeWithException(it) })
}

/** Many values. Registered only while someone is collecting. */
fun Sensor.readings(): Flow<Int> = callbackFlow {
    val listener: (Int) -> Unit = { trySend(it) }
    register(listener)
    awaitClose { unregister(listener) }
}
