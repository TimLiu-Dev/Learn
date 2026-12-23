package drills

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

/**
 * A callback API that is safe to call from plain Swift or Objective-C.
 *  - Deliver each value to onEach until the subscription is cancelled.
 *  - If the flow fails, call onError once with a readable message. Never throw.
 *  - Call onError for failures only, never for cancellation.
 *  - cancel() can be called any number of times.
 */
class FlowBridge<T : Any>(private val source: Flow<T>, private val scope: CoroutineScope) {
    fun subscribe(onEach: (T) -> Unit, onError: (String) -> Unit): Subscription = TODO("Lesson 38")
}
