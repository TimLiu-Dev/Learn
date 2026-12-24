package dev.pulse.realtime

import dev.pulse.model.Incident
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.timeout
import kotlinx.io.IOException

public class IncidentFeed(private val transport: FeedTransport) {
    /** Thrown inside one connection to leave it early. Never reaches the caller. */
    private class MissedMessage : Exception()

    @OptIn(FlowPreview::class)
    public fun states(): Flow<FeedState> = flow {
        var state = FeedState()
        var failures = 0
        var afterGap = false // did we connect because of a gap, and has nothing arrived in order since?
        emit(state)
        while (true) {
            var last = -1L
            var reconnectNow = false
            try {
                transport.connect()
                    // Turn "connection lost" into a normal end, and do it BEFORE timeout. timeout runs the
                    // connection in a child coroutine, and a crash there would drop the last message.
                    .catch { if (it !is IOException) throw it }
                    .timeout(SILENCE_MS.milliseconds)
                    .collect { message ->
                        when (message) {
                            is FeedMessage.Snapshot -> {
                                failures = 0
                                last = message.seq
                                state = FeedState(message.incidents, isLive = true)
                                emit(state)
                            }
                            is FeedMessage.Change -> {
                                if (message.seq <= last) return@collect
                                if (message.seq != last + 1) throw MissedMessage()
                                last = message.seq
                                afterGap = false
                                state = state.copy(incidents = state.incidents.upsert(message.incident))
                                emit(state)
                            }
                            is FeedMessage.Heartbeat -> if (message.seq > last) throw MissedMessage() else afterGap = false
                        }
                    }
            } catch (e: MissedMessage) {
                // At once, but only the first time. If the new list is behind as well, hurrying does not help.
                reconnectNow = !afterGap
                afterGap = true
            } catch (e: TimeoutCancellationException) {
                // Silence. This is the timeout operator's own exception, not our collector being cancelled.
            }
            if (reconnectNow) continue
            state = state.copy(isLive = false)
            emit(state)
            delay(backoffMs(failures++))
        }
    }.distinctUntilChanged()

    private fun backoffMs(failures: Int): Long = (1_000L shl failures.coerceAtMost(5)).coerceAtMost(30_000)

    private fun List<Incident>.upsert(new: Incident) =
        if (any { it.id == new.id }) map { if (it.id == new.id) new else it } else this + new

    public companion object { public const val SILENCE_MS: Long = 25_000 }
}
