package dev.pulse.realtime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * MILESTONE 1 - a feed you can trust (lessons 19 and 43)
 *
 * states() connects, keeps the list up to date, and reconnects for as long as it is collected.
 *
 *  - Snapshot: replace the list, isLive = true.
 *  - Change with seq == last + 1: add or replace that incident. seq <= last: a duplicate, ignore it.
 *  - Change or Heartbeat that shows we missed something: reconnect AT ONCE to get a new snapshot.
 *    If that new connection has a gap too, before anything arrived in order, wait as for a lost
 *    connection. Otherwise a server that is behind makes every phone reconnect in a tight loop.
 *  - Nothing at all for SILENCE_MS: the connection is dead even if the socket says it is open. Reconnect.
 *  - Connection lost: emit isLive = false but KEEP the list. Wait 1 s, 2 s, 4 s ... up to 30 s.
 *    The wait returns to 1 s after a snapshot arrives.
 *  - Cancelling the collector must stop everything.
 *
 * Run: ./gradlew :core:realtime:jvmTest --tests "*M1*"
 */
public class IncidentFeed(private val transport: FeedTransport) {
    public fun states(): Flow<FeedState> = flowOf(FeedState())

    public companion object { public const val SILENCE_MS: Long = 25_000 }
}
