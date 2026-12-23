package dev.pulse.incidents

import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus.*
import dev.pulse.model.Severity.*
import dev.pulse.realtime.FeedState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class M2IncidentStoreTest {
    private val db = Incident("db", "Database slow", HIGH, OPEN)
    private val feed = MutableStateFlow(FeedState(listOf(db), true))
    private val calls = mutableListOf<String>()
    private var answer = CompletableDeferred<Boolean>()

    private fun TestScope.store(): IncidentStore {
        val store = IncidentStore(feed, { calls += it; answer.await() }, backgroundScope)
        backgroundScope.launch { store.state.collect {} }
        runCurrent()
        return store
    }
    private fun IncidentStore.only() = state.value.rows.single()

    @Test fun sorts_and_hides_resolved() = runTest {
        feed.value = FeedState(listOf(
            Incident("1", "b", LOW, OPEN), Incident("2", "z", CRITICAL, ACKNOWLEDGED), Incident("3", "c", CRITICAL, OPEN),
            Incident("4", "a", CRITICAL, OPEN), Incident("5", "gone", CRITICAL, RESOLVED),
        ), true)
        val state = store().state.value
        assertEquals(listOf("4", "3", "2", "1"), state.rows.map { it.incident.id }); assertTrue(state.isLive)
    }

    @Test fun shows_the_change_before_the_server_answers() = runTest {
        val store = store(); store.acknowledge("db"); runCurrent()
        assertEquals(IncidentRow(db.copy(status = ACKNOWLEDGED), isSaving = true), store.only())
    }

    @Test fun double_tap_sends_once() = runTest {
        val store = store(); store.acknowledge("db"); store.acknowledge("db"); runCurrent()
        assertEquals(listOf("db"), calls)
    }

    @Test fun no_flicker_between_reply_and_feed() = runTest {
        val store = store(); store.acknowledge("db"); answer.complete(true); runCurrent()
        assertEquals(IncidentRow(db.copy(status = ACKNOWLEDGED), isSaving = false), store.only())
        feed.value = FeedState(listOf(db.copy(status = ACKNOWLEDGED)), true); runCurrent()
        assertEquals(IncidentRow(db.copy(status = ACKNOWLEDGED), isSaving = false), store.only())
        feed.value = FeedState(listOf(db), true); runCurrent()
        assertEquals(OPEN, store.only().incident.status, "Reopened by someone else, so show it as open")
    }

    @Test fun the_feed_may_confirm_first() = runTest {
        val store = store(); store.acknowledge("db"); runCurrent()
        feed.value = FeedState(listOf(db.copy(status = ACKNOWLEDGED)), true); runCurrent()
        answer.complete(true); runCurrent()
        feed.value = FeedState(listOf(db), true); runCurrent()
        assertEquals(OPEN, store.only().incident.status)
    }

    @Test fun refusal_rolls_back() = runTest {
        val store = store(); store.acknowledge("db"); answer.complete(false); runCurrent()
        assertEquals(IncidentRow(db, false), store.only()); assertEquals("db", store.state.value.failedId)
        store.dismissError(); runCurrent(); assertNull(store.state.value.failedId)
    }

    @Test fun no_connection_rolls_back_and_can_be_retried() = runTest {
        val store = store(); store.acknowledge("db"); answer.completeExceptionally(IOException("offline")); runCurrent()
        assertEquals("db", store.state.value.failedId)
        answer = CompletableDeferred(true); store.acknowledge("db"); runCurrent()
        assertNull(store.state.value.failedId); assertEquals(ACKNOWLEDGED, store.only().incident.status); assertEquals(2, calls.size)
    }
}
