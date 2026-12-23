package mobile

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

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
suspend fun LegacyCall.await(): String = suspendCoroutine { cont ->
    // TODO: errors are lost, and the call keeps running after cancellation
    enqueue({ cont.resume(it) }, { })
}

/** Many values. Registered only while someone is collecting. */
fun Sensor.readings(): Flow<Int> = flow {
    // TODO: use callbackFlow and awaitClose
}
