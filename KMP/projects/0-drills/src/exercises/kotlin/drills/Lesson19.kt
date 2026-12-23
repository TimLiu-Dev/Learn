package drills

import kotlinx.coroutines.flow.Flow

/**
 * Keep a live feed running across dropped connections.
 *  - connect(afterId) opens a connection and streams events newer than afterId (null = from now).
 *  - When it ends or throws, wait, then reconnect after the last id you received.
 *  - Wait 1s, 2s, 4s ... up to 30s. Reset to 1s once a connection delivers an event.
 *  - The server may resend events after a reconnect: drop any id you have already emitted.
 *  - Cancelling the collector must stop everything.
 */
fun resilientFeed(connect: (afterId: Long?) -> Flow<LiveEvent>): Flow<LiveEvent> = TODO("Lesson 19")
