package drills

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Lesson19Test {
    private fun event(id: Long) = LiveEvent(id, "e$id")

    @Test fun resumes_after_the_last_id_without_duplicates() = runTest {
        val asked = mutableListOf<Long?>()
        val feed = resilientFeed { after ->
            asked += after
            if (after == null) flow { emit(event(1)); emit(event(2)); error("dropped") }
            else flowOf(event(2), event(3)) // the server resends 2
        }
        assertEquals(listOf(1L, 2L, 3L), feed.take(3).toList().map { it.id })
        assertEquals(listOf(null, 2L), asked)
    }

    @Test fun backs_off_up_to_thirty_seconds() = runTest {
        val times = mutableListOf<Long>()
        val job = launch { resilientFeed { times += currentTime; flow { error("down") } }.collect() }
        advanceTimeBy(95_000)
        job.cancelAndJoin()
        assertEquals(listOf(1_000L, 2_000, 4_000, 8_000, 16_000, 30_000, 30_000), times.zipWithNext { a, b -> b - a })
    }

    @Test fun a_delivered_event_resets_the_wait() = runTest {
        val times = mutableListOf<Long>()
        val job = launch {
            resilientFeed { times += currentTime; if (times.size == 3) flowOf(event(1)) else emptyFlow() }.collect()
        }
        advanceTimeBy(4_500)
        job.cancelAndJoin()
        assertEquals(listOf(0L, 1_000, 3_000, 4_000), times)
    }

    @Test fun collector_failures_are_not_swallowed() = runTest {
        var connections = 0
        assertFailsWith<IllegalStateException> {
            resilientFeed { connections++; flowOf(event(1)) }.collect { error("bug in the UI") }
        }
        assertEquals(1, connections)
    }
}
