package dev.pulse.sdk

import dev.pulse.incidents.IncidentStore
import dev.pulse.realtime.IncidentFeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** The front door for both apps. Create one and keep it for as long as the app runs. */
public class PulseSdk private constructor(private val scope: CoroutineScope, public val incidents: IncidentsClient) {
    /** Stops everything. The object cannot be used again. */
    public fun close() { scope.cancel() }

    public companion object {
        public fun demo(): PulseSdk {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            val backend = DemoBackend()
            val store = IncidentStore(IncidentFeed(backend).states(), backend, scope)
            return PulseSdk(scope, IncidentsClient(store.state, store::acknowledge, store::dismissError, scope))
        }
    }
}
