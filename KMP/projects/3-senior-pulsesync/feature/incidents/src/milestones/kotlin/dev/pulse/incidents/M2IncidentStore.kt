package dev.pulse.incidents

import dev.pulse.realtime.FeedState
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
 *  - Server says no, or cannot be reached: go back to what the feed says and set failedId.
 *
 * Run: ./gradlew :feature:incidents:jvmTest --tests "*M2*"
 */
public class IncidentStore(feed: Flow<FeedState>, private val api: AcknowledgeApi, private val scope: CoroutineScope) {
    public val state: StateFlow<IncidentsState> = MutableStateFlow(IncidentsState())
    public fun acknowledge(id: String) {}
    public fun dismissError() {}
}
