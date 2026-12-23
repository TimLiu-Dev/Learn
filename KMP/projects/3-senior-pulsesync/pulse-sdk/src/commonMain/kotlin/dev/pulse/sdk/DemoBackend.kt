package dev.pulse.sdk

import dev.pulse.incidents.AcknowledgeApi
import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus
import dev.pulse.model.Severity
import dev.pulse.realtime.FeedMessage
import dev.pulse.realtime.FeedTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.io.IOException

/**
 * A pretend server, so the apps run without one. It drops the connection now and then,
 * like a phone in a lift. For a real server, use WebSocketTransport instead.
 */
internal class DemoBackend : FeedTransport, AcknowledgeApi {
    private data class Server(val seq: Long, val incidents: Map<String, Incident>, val changedId: String? = null)

    private val server = MutableStateFlow(
        Server(1, listOf(
            Incident("db", "Database replies are slow", Severity.HIGH, IncidentStatus.OPEN),
            Incident("pay", "Payments failing in Spain", Severity.CRITICAL, IncidentStatus.OPEN),
            Incident("img", "Some images load twice", Severity.LOW, IncidentStatus.ACKNOWLEDGED),
        ).associateBy { it.id }),
    )

    private fun change(incident: Incident) =
        server.update { Server(it.seq + 1, it.incidents + (incident.id to incident), incident.id) }

    override suspend fun acknowledge(id: String): Boolean {
        delay(700)
        val incident = server.value.incidents[id] ?: return false
        change(incident.copy(status = IncidentStatus.ACKNOWLEDGED))
        return true
    }

    override fun connect(): Flow<FeedMessage> = flow {
        delay(400)
        val start = server.value
        var sent = start.seq
        emit(FeedMessage.Snapshot(start.seq, start.incidents.values.toList()))
        repeat(TICKS_PER_CONNECTION) { tick ->
            delay(500)
            val now = server.value
            // If two changes happened in one tick, this seq jumps and the app notices the gap.
            val changed = now.changedId?.let { now.incidents[it] }
            if (now.seq > sent && changed != null) emit(FeedMessage.Change(now.seq, changed))
            else if (tick % 20 == 0) emit(FeedMessage.Heartbeat(now.seq))
            sent = now.seq
        }
        throw IOException("Demo: connection dropped")
    }

    private companion object { const val TICKS_PER_CONNECTION = 60 }
}
