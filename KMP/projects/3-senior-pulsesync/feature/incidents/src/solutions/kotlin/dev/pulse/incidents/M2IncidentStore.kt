package dev.pulse.incidents

import dev.pulse.model.IncidentStatus
import dev.pulse.realtime.FeedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException

public class IncidentStore(feed: Flow<FeedState>, private val api: AcknowledgeApi, private val scope: CoroutineScope) {
    private enum class Ack { SENDING, WAITING_FOR_FEED }
    private data class Local(val acks: Map<String, Ack> = emptyMap(), val failedId: String? = null)

    private val local = MutableStateFlow(Local())

    public val state: StateFlow<IncidentsState> = feed
        .onEach { forgetConfirmed(it) }
        .combine(local) { feed, local -> render(feed, local) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), IncidentsState())

    public fun acknowledge(id: String) {
        var isNew = false
        local.update {
            isNew = id !in it.acks
            if (isNew) it.copy(acks = it.acks + (id to Ack.SENDING), failedId = null) else it
        }
        if (!isNew) return
        scope.launch {
            val accepted = try { api.acknowledge(id) } catch (e: IOException) { false }
            local.update {
                when {
                    !accepted -> it.copy(acks = it.acks - id, failedId = id)
                    // The feed may already have confirmed it, and then there is nothing to wait for.
                    id in it.acks -> it.copy(acks = it.acks + (id to Ack.WAITING_FOR_FEED))
                    else -> it
                }
            }
        }
    }

    public fun dismissError() { local.update { it.copy(failedId = null) } }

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
                else IncidentRow(incident.copy(status = IncidentStatus.ACKNOWLEDGED), isSaving = ack == Ack.SENDING)
            }
            .sortedWith(
                compareByDescending<IncidentRow> { it.incident.severity }
                    .thenBy { it.incident.status }.thenBy { it.incident.title },
            )
        return IncidentsState(rows, feed.isLive, local.failedId)
    }
}
