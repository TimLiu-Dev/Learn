package drills

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Lesson07Test {
    @Test fun runs_in_parallel() = runTest {
        val result = loadDashboard({ delay(100); "Ana" }, { delay(100); listOf("a") })
        assertEquals(Dashboard("Ana", listOf("a"), false), result)
        assertEquals(100, currentTime, "Two 100 ms calls in parallel take 100 ms, not 200")
    }

    @Test fun alerts_failure_is_isolated() = runTest {
        val result = loadDashboard({ delay(50); "Ana" }, { error("alerts down") })
        assertEquals(Dashboard("Ana", emptyList(), true), result)
    }

    @Test fun profile_failure_fails_the_load() = runTest {
        assertFailsWith<IllegalStateException> { loadDashboard({ error("no profile") }, { emptyList() }) }
    }

    @Test fun cancellation_is_not_reported_as_a_failure() = runTest {
        var finished: Dashboard? = null
        var alertsCancelled = false
        val job = launch {
            finished = loadDashboard({ delay(10); "Ana" }, {
                try { awaitCancellation() } finally { alertsCancelled = true }
            })
        }
        advanceTimeBy(20)
        job.cancelAndJoin()
        assertNull(finished, "A cancelled load must not produce a result")
        assertTrue(alertsCancelled)
    }

    @Test fun cancellation_thrown_by_alerts_is_rethrown() = runTest {
        assertFailsWith<CancellationException> {
            loadDashboard({ "Ana" }, { throw CancellationException("stop") })
        }
    }
}
