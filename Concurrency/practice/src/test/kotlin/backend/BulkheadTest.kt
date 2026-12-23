package backend

import foundations.race
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class BulkheadTest {
    @Test fun `never more than three at once`() {
        val bulkhead = Bulkhead(3, maxWaitMs = 5_000)
        val active = AtomicInteger()
        val peak = AtomicInteger()
        race(20) {
            bulkhead.call {
                peak.accumulateAndGet(active.incrementAndGet(), ::maxOf)
                Thread.sleep(20)
                active.decrementAndGet()
            }
        }
        assertEquals(3, peak.get())
    }

    @Test fun `extra callers fail quickly`() {
        val bulkhead = Bulkhead(2, maxWaitMs = 50)
        val refused = AtomicInteger()
        val start = System.nanoTime()
        race(10) { try { bulkhead.call { Thread.sleep(500) } } catch (e: OverloadedException) { refused.incrementAndGet() } }
        assertEquals(8, refused.get())
        assertTrue((System.nanoTime() - start) / 1_000_000 < 900)
    }

    @Test fun `a failing call gives its place back`() {
        val bulkhead = Bulkhead(1, maxWaitMs = 50)
        repeat(5) { assertFailsWith<IllegalStateException> { bulkhead.call { error("boom") } } }
        assertEquals("ok", bulkhead.call { "ok" })
        // Guard: the limit must really exist
        bulkhead.call { race(1) { assertFailsWith<OverloadedException> { bulkhead.call { } } } }
    }
}
