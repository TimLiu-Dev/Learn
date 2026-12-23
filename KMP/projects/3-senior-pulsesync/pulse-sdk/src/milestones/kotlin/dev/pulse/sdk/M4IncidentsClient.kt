package dev.pulse.sdk

import dev.pulse.incidents.IncidentsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

public fun interface Subscription { public fun cancel() }

/**
 * MILESTONE 4 - an API that Swift developers enjoy (lesson 38)
 *
 *  - currentState: the state right now, for the first frame.
 *  - observe(): call onState with the current state and every later one, on the main thread
 *    (the scope you are given already runs there). Return a Subscription.
 *  - After cancel() returns there must be no more calls, even for a state already on its way.
 *    Swift frees its view model right after this.
 *  - One subscriber cancelling must not affect the others.
 *  - No Flow, no CoroutineScope and no suspend in the public API. Those belong to Kotlin.
 *
 * Run:    ./gradlew :pulse-sdk:jvmTest --tests "*M4*"
 * Then:   see the README for the public API check.
 */
public class IncidentsClient internal constructor(
    private val state: StateFlow<IncidentsState>,
    private val onAcknowledge: (String) -> Unit,
    private val onDismissError: () -> Unit,
    private val scope: CoroutineScope,
) {
    public val currentState: IncidentsState get() = IncidentsState()
    public fun observe(onState: (IncidentsState) -> Unit): Subscription = Subscription { }
    public fun acknowledge(id: String) {}
    public fun dismissError() {}
}
