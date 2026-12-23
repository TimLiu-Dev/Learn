package dev.pulse.sdk

import dev.pulse.incidents.IncidentsState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class M4IncidentsClientTest {
    private val state = MutableStateFlow(IncidentsState(failedId = "0"))
    private val calls = mutableListOf<String>()
    private fun TestScope.client() = IncidentsClient(state, { calls += it }, { calls += "dismiss" }, backgroundScope)

    @Test fun starts_with_the_current_state() = runTest {
        val seen = mutableListOf<String?>(); val client = client()
        assertEquals("0", client.currentState.failedId)
        client.observe { seen += it.failedId }; runCurrent()
        state.value = IncidentsState(failedId = "1"); runCurrent()
        assertEquals(listOf<String?>("0", "1"), seen)
    }

    @Test fun nothing_arrives_after_cancel() = runTest {
        val seen = mutableListOf<String?>()
        val subscription = client().observe { seen += it.failedId }; runCurrent()
        state.value = IncidentsState(failedId = "1") // already on its way
        subscription.cancel(); runCurrent()
        assertEquals(listOf<String?>("0"), seen)
    }

    @Test fun subscribers_are_independent() = runTest {
        val seen = mutableListOf<String?>(); val client = client()
        val first = client.observe { }; client.observe { seen += it.failedId }; runCurrent()
        first.cancel(); state.value = IncidentsState(failedId = "1"); runCurrent()
        assertEquals("1", seen.last())
    }

    @Test fun actions_are_passed_on() = runTest {
        client().apply { acknowledge("db"); dismissError() }
        assertEquals(listOf("db", "dismiss"), calls)
    }
}
