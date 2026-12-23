package dev.pulse.realtime

import dev.pulse.model.Incident
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Every message carries the server's sequence number, so the app can tell when it missed one. */
@Serializable
public sealed interface FeedMessage {
    public val seq: Long

    /** Always the first message on a connection: the complete list. */
    @Serializable @SerialName("snapshot")
    public data class Snapshot(override val seq: Long, val incidents: List<Incident>) : FeedMessage

    /** One incident was added or replaced. Raises seq by one. */
    @Serializable @SerialName("change")
    public data class Change(override val seq: Long, val incident: Incident) : FeedMessage

    /** Sent every 10 seconds when nothing changes. Repeats the latest seq. */
    @Serializable @SerialName("heartbeat")
    public data class Heartbeat(override val seq: Long) : FeedMessage
}

/** Collecting opens one connection. The flow ends, or throws IOException, when the connection does. */
public fun interface FeedTransport {
    public fun connect(): Flow<FeedMessage>
}

/** isLive = false means the list is the last thing we heard, and it may be old. */
public data class FeedState(val incidents: List<Incident> = emptyList(), val isLive: Boolean = false)
