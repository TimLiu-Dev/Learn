package drills

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class FlowBridge<T : Any>(private val source: Flow<T>, private val scope: CoroutineScope) {
    fun subscribe(onEach: (T) -> Unit, onError: (String) -> Unit): Subscription {
        // catch{} never sees cancellation, so onError only reports real failures.
        val job = source.onEach { onEach(it) }.catch { onError(it.message ?: "Unknown error") }.launchIn(scope)
        return object : Subscription {
            override fun cancel() = job.cancel()
        }
    }
}
