package drills

import app.cash.turbine.test
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Lesson26Test {
    @Test fun waits_for_a_pause_then_searches_once() = runTest {
        val typed = MutableSharedFlow<String>()
        val searched = mutableListOf<String>()
        searchStates(typed) { searched += it; listOf("hit $it") }.test {
            typed.emit("p"); delay(100); typed.emit("pu"); delay(100); typed.emit("pump")
            assertEquals(SearchState.Loading, awaitItem())
            assertEquals(500, currentTime)
            assertEquals(SearchState.Results(listOf("hit pump")), awaitItem())
            assertEquals(listOf("pump"), searched)
        }
    }

    @Test fun blank_is_idle_immediately() = runTest {
        val typed = MutableSharedFlow<String>()
        searchStates(typed) { fail("must not search") }.test {
            typed.emit("   ")
            assertEquals(SearchState.Idle, awaitItem())
            assertEquals(0, currentTime)
        }
    }

    @Test fun new_text_cancels_the_running_search() = runTest {
        val typed = MutableSharedFlow<String>()
        searchStates(typed) { if (it == "slow") delay(10_000); listOf(it) }.test {
            typed.emit("slow")
            assertEquals(SearchState.Loading, awaitItem())
            typed.emit("fast")
            assertEquals(SearchState.Loading, awaitItem())
            assertEquals(SearchState.Results(listOf("fast")), awaitItem())
            delay(20_000)
            expectNoEvents()
        }
    }

    @Test fun failure_is_a_state_not_the_end() = runTest {
        val typed = MutableSharedFlow<String>()
        searchStates(typed) { if (it == "bad") error("500") else listOf(it) }.test {
            typed.emit("bad")
            assertEquals(SearchState.Loading, awaitItem())
            assertEquals(SearchState.Failed, awaitItem())
            typed.emit("good")
            assertEquals(SearchState.Loading, awaitItem())
            assertEquals(SearchState.Results(listOf("good")), awaitItem())
        }
    }

    @Test fun same_text_is_not_searched_twice() = runTest {
        val typed = MutableSharedFlow<String>()
        var calls = 0
        searchStates(typed) { calls++; listOf(it) }.test {
            typed.emit("pump"); awaitItem(); awaitItem()
            typed.emit("pump "); delay(1_000)
            expectNoEvents()
            assertEquals(1, calls)
        }
    }
}
