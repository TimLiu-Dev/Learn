package foundations

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardTest {
    @Test fun `requests overlap`() = runTest {
        val result = loadDashboard({ delay(300); "Ada" }, { delay(200); 12 })
        assertEquals(Dashboard("Ada", 12), result)
        assertEquals(300, currentTime) // virtual time: the slower request, not the sum
    }

    @Test fun `one failure cancels the other`() = runTest {
        var cancelled = false
        val failure = runCatching {
            loadDashboard(
                { try { delay(1_000); "Ada" } catch (e: CancellationException) { cancelled = true; throw e } },
                { delay(10); error("offline") },
            )
        }.exceptionOrNull()
        assertEquals("offline", failure?.message)
        assertTrue(cancelled)
    }
}
