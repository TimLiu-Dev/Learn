package backend

import kotlinx.coroutines.*
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class HotCacheTest {
    private var loads = 0

    @Test fun `first callers share one load`() = runTest {
        val cache = HotCache(backgroundScope, 1_000, { currentTime }) { delay(200); "v${++loads}" }
        assertEquals(List(50) { "v1" }, List(50) { async { cache.get() } }.awaitAll())
        assertEquals(200, currentTime)
    }

    @Test fun `stale value is returned at once and refreshed once`() = runTest {
        val cache = HotCache(backgroundScope, 1_000, { currentTime }) { delay(200); "v${++loads}" }
        cache.get()
        advanceTimeBy(1_000)
        val before = currentTime
        assertEquals(List(50) { "v1" }, List(50) { async { cache.get() } }.awaitAll())
        assertEquals(before, currentTime, "Nobody should wait for the refresh")
        advanceTimeBy(201)
        assertEquals("v2", cache.get())
        assertEquals(2, loads)
    }

    @Test fun `a failed refresh keeps the old value`() = runTest {
        val cache = HotCache(backgroundScope, 1_000, { currentTime }) { if (++loads == 2) error("db down") else "v$loads" }
        cache.get()
        advanceTimeBy(1_001)
        assertEquals("v1", cache.get())
        runCurrent()
        assertEquals("v1", cache.get())
        runCurrent()
        assertEquals("v3", cache.get())
    }

    @Test fun `one caller giving up does not cancel the load for the rest`() = runTest {
        val cache = HotCache(backgroundScope, 1_000, { currentTime }) { delay(200); "v${++loads}" }
        val first = launch { cache.get() }
        val second = async { cache.get() }
        runCurrent()
        first.cancel()
        assertEquals("v1", second.await())
        assertEquals(1, loads)
    }
}
