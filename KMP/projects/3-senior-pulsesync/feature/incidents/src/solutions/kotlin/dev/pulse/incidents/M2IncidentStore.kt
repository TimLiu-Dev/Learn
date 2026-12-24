package dev.pulse.incidents

import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus
import dev.pulse.realtime.FeedState
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException

/** For the SDK only. Swift talks to IncidentsClient, so this stays out of the framework. */
@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public class IncidentStore(feed: Flow<FeedState>, private val api: AcknowledgeApi, private val scope: CoroutineScope) {
    private class Ack(val isSending: Boolean) // compared by identity: two taps are two different acks
    private data class Local(val acks: Map<String, Ack> = emptyMap(), val failedId: String? = null)

    private val local = MutableStateFlow(Local())

    public val state: StateFlow<IncidentsState> = feed
        .map { remember(it) }
        .onEach { forgetConfirmed(it) }
        .combine(local) { feed, local -> render(feed, local) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), IncidentsState())

    public fun acknowledge(id: String) {
        var isNew = false
        local.update {
            isNew = id !in it.acks
            if (isNew) it.copy(acks = it.acks + (id to Ack(isSending = true)), failedId = null) else it
        }
        if (!isNew) return
        scope.launch {
            val accepted = try { api.acknowledge(id) } catch (e: IOException) { false }
            val waiting = Ack(isSending = false)
            local.update {
                when {
                    !accepted -> it.copy(acks = it.acks - id, failedId = id)
                    // The feed may already have confirmed it, and then there is nothing to wait for.
                    id in it.acks -> it.copy(acks = it.acks + (id to waiting))
                    else -> it
                }
            }
            // Someone may reopen it before we hear anything. So after a while, believe the feed again.
            delay(CONFIRM_MS)
            state.first { it.isLive }
            local.update { if (it.acks[id] === waiting) it.copy(acks = it.acks - id) else it }
        }
    }

    public fun dismissError() { local.update { it.copy(failedId = null) } }

    // When the screen returns, the feed starts again with an empty list. Show the old one until it is live.
    private var known = emptyList<Incident>()
    private fun remember(feed: FeedState): FeedState {
        if (feed.isLive) known = feed.incidents
        return feed.copy(incidents = known)
    }

    private fun forgetConfirmed(feed: FeedState) {
        val open = feed.incidents.filter { it.status == IncidentStatus.OPEN }.mapTo(HashSet()) { it.id }
        local.update { it.copy(acks = it.acks.filterKeys { id -> id in open }) }
    }

    private fun render(feed: FeedState, local: Local): IncidentsState {
        val rows = feed.incidents
            .filter { it.status != IncidentStatus.RESOLVED }
            .map { incident ->
                val ack = local.acks[incident.id]
                if (ack == null || incident.status != IncidentStatus.OPEN) IncidentRow(incident, isSaving = false)
                else IncidentRow(incident.copy(status = IncidentStatus.ACKNOWLEDGED), isSaving = ack.isSending)
            }
            .sortedWith(
                compareByDescending<IncidentRow> { it.incident.severity }
                    .thenBy { it.incident.status }.thenBy { it.incident.title },
            )
        return IncidentsState(rows, feed.isLive, local.failedId)
    }

    public companion object { public const val CONFIRM_MS: Long = 10_000 }
}
