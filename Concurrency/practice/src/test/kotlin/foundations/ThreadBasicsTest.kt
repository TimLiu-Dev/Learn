package foundations

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class ThreadBasicsTest {
    @Test fun `every task gets its own thread`() {
        val threads = ConcurrentHashMap.newKeySet<Thread>()
        ThreadBasics.runAll(List(4) { Runnable { threads.add(Thread.currentThread()) } })
        assertEquals(4, threads.size)
        assertFalse(Thread.currentThread() in threads)
    }

    @Test fun `tasks overlap and runAll waits for them`() {
        val allHere = CountDownLatch(3)
        val met = AtomicInteger()
        ThreadBasics.runAll(List(3) {
            Runnable { allHere.countDown(); if (allHere.await(2, TimeUnit.SECONDS)) met.incrementAndGet() }
        })
        assertEquals(3, met.get(), "Each task should see the other two running")
    }

    @Test fun `interrupt stops a sleeping poller`() = stops { Thread.sleep(50) }

    @Test fun `interrupt stops a busy poller`() = stops { Thread.onSpinWait() }

    private fun stops(step: () -> Unit) {
        val stopped = CountDownLatch(1)
        val poller = ThreadBasics.startPoller({ step() }) { stopped.countDown() }
        Thread.sleep(30)
        poller.interrupt()
        assertTrue(stopped.await(1, TimeUnit.SECONDS), "Poller ignored the interrupt")
    }
}
