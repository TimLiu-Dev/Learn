package dev.pulse.realtime

import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus.*
import dev.pulse.model.Severity.*
import dev.pulse.realtime.FeedMessage.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class M1IncidentFeedTest {
    private val db = Incident("db", "Database slow", HIGH, OPEN)
    private val api = Incident("api", "API errors", CRITICAL, OPEN)
    private val connectedAt = mutableListOf<Long>()
    private val seen = mutableListOf<FeedState>()

    /** Each script is one connection. After the last one, connections stay open and silent. */
    private fun TestScope.start(vararg scripts: suspend FlowCollector<FeedMessage>.() -> Unit) = backgroundScope.launch {
        IncidentFeed {
            flow {
                val script = scripts.getOrNull(connectedAt.size)
                connectedAt += currentTime
                if (script == null) awaitCancellation() else script()
            }
        }.states().collect { seen += it }
    }

    @Test fun snapshot_then_changes() = runTest {
        start({ emit(Snapshot(5, listOf(db))); emit(Change(6, api)); emit(Change(7, db.copy(status = RESOLVED))); awaitCancellation() })
        runCurrent()
        assertEquals(FeedState(listOf(db.copy(status = RESOLVED), api), true), seen.last())
    }

    @Test fun duplicates_are_ignored() = runTest {
        start({ emit(Snapshot(5, listOf(db))); emit(Change(6, api)); emit(Change(6, api.copy(title = "old"))); awaitCancellation() })
        runCurrent()
        assertEquals(listOf(db, api), seen.last().incidents)
    }

    @Test fun a_gap_reconnects_at_once() = runTest {
        start({ emit(Snapshot(5, listOf(db))); emit(Change(8, api)); awaitCancellation() }, { emit(Snapshot(8, listOf(api))); awaitCancellation() })
        runCurrent()
        assertEquals(listOf(0L, 0L), connectedAt); assertEquals(FeedState(listOf(api), true), seen.last())
    }

    @Test fun a_heartbeat_can_reveal_a_gap() = runTest {
        start({ emit(Snapshot(5, listOf(db))); emit(Heartbeat(5)); delay(10); emit(Heartbeat(6)); awaitCancellation() }, { emit(Snapshot(6, listOf(api))); awaitCancellation() })
        advanceTimeBy(5); assertEquals(1, connectedAt.size)
        advanceTimeBy(10); assertEquals(FeedState(listOf(api), true), seen.last())
    }

    @Test fun a_server_that_stays_behind_does_not_cause_a_tight_loop() = runTest {
        // Every snapshot is older than the heartbeat after it.
        start(*Array(50) { { emit(Snapshot(5, listOf(db))); emit(Heartbeat(6)); awaitCancellation() } })
        advanceTimeBy(5_500)
        assertTrue(connectedAt.size in 2..8, "Connected ${connectedAt.size} times in 5 seconds")
    }

    @Test fun losing_the_connection_keeps_the_list() = runTest {
        start({ emit(Snapshot(5, listOf(db))); throw IOException("lost") })
        runCurrent()
        assertEquals(FeedState(listOf(db), isLive = false), seen.last())
    }

    @Test fun waits_longer_after_each_failure_and_resets() = runTest {
        val fail: suspend FlowCollector<FeedMessage>.() -> Unit = { throw IOException("lost") }
        start(fail, fail, fail, { emit(Snapshot(1, emptyList())); throw IOException("lost") }, fail)
        advanceTimeBy(9_001)
        assertEquals(listOf(0L, 1_000, 3_000, 7_000, 8_000), connectedAt.take(5))
    }

    @Test fun waiting_is_capped() = runTest {
        start(*Array(12) { { throw IOException("lost") } })
        advanceTimeBy(300_000)
        assertEquals(30_000, connectedAt.take(12).zipWithNext { a, b -> b - a }.max())
    }

    @Test fun silence_means_the_connection_is_dead() = runTest {
        start({ emit(Snapshot(5, listOf(db))); awaitCancellation() })
        advanceTimeBy(IncidentFeed.SILENCE_MS - 1); assertTrue(seen.last().isLive)
        advanceTimeBy(2_000); assertFalse(seen.last().isLive); assertEquals(2, connectedAt.size)
    }

    @Test fun cancelling_stops_reconnecting() = runTest {
        val job = start({ throw IOException("lost") })
        runCurrent(); assertEquals(1, connectedAt.size); job.cancel()
        advanceTimeBy(100_000); assertEquals(1, connectedAt.size)
    }
}
