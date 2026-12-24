package dev.pulse.sdk

import dev.pulse.incidents.IncidentsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Not just "Subscription": Apple's Combine has one, and Swift could not tell them apart.
public fun interface PulseSubscription { public fun cancel() }

public class IncidentsClient internal constructor(
    private val state: StateFlow<IncidentsState>,
    private val onAcknowledge: (String) -> Unit,
    private val onDismissError: () -> Unit,
    private val scope: CoroutineScope,
) {
    public val currentState: IncidentsState get() = state.value

    /** Calls [onState] on the main thread, starting with the current state. Call cancel() from the main thread. */
    public fun observe(onState: (IncidentsState) -> Unit): PulseSubscription {
        // collect suspends between values, and cancelling makes that suspension throw,
        // so on one thread nothing can be delivered after cancel() returns.
        val job = scope.launch { state.collect { onState(it) } }
        return PulseSubscription { job.cancel() }
    }

    public fun acknowledge(id: String): Unit = onAcknowledge(id)
    public fun dismissError(): Unit = onDismissError()
}
