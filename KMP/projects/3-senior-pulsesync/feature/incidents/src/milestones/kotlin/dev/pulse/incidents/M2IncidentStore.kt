package dev.pulse.incidents

import dev.pulse.realtime.FeedState
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * MILESTONE 2 - optimistic actions on live data (lessons 22 and 36)
 *
 *  - Rows: unresolved only, most severe first, then OPEN before ACKNOWLEDGED, then by title.
 *  - acknowledge(id) shows ACKNOWLEDGED with isSaving = true before the server answers.
 *  - A second tap on the same incident while saving sends nothing.
 *  - Server says yes: keep showing ACKNOWLEDGED until the FEED says so too. Otherwise the row
 *    flickers back to OPEN between the reply and the feed update.
 *    Do not wait for ever: someone may reopen it at once. CONFIRM_MS after the reply, as soon as
 *    the feed is live, show what the feed says.
 *  - The feed starts again with an empty, not live list when the screen comes back. Keep showing
 *    the last live list, and keep acknowledgements that are still being sent.
 *  - Server says no, or cannot be reached: go back to what the feed says and set failedId.
 *
 * Run: ./gradlew :feature:incidents:jvmTest --tests "*M2*"
 */
@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC // Swift talks to IncidentsClient, so this stays out of the framework
public class IncidentStore(feed: Flow<FeedState>, private val api: AcknowledgeApi, private val scope: CoroutineScope) {
    public val state: StateFlow<IncidentsState> = MutableStateFlow(IncidentsState())
    public fun acknowledge(id: String) {}
    public fun dismissError() {}

    public companion object { public const val CONFIRM_MS: Long = 10_000 }
}
