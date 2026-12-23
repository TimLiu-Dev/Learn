package foundations

import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.*

class PoolsTest {
    @Test fun `caller runs the task when threads and queue are full`() {
        val pool = newBoundedPool(threads = 1, queueSize = 1)
        val release = CountDownLatch(1)
        val ranOn = ConcurrentHashMap<Int, Thread>()
        pool.execute { release.await(2, TimeUnit.SECONDS) } // occupies the thread
        pool.execute { ranOn[1] = Thread.currentThread() }  // occupies the queue
        pool.execute { ranOn[2] = Thread.currentThread() }  // nowhere to go
        assertEquals(Thread.currentThread(), ranOn[2])
        release.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(2, TimeUnit.SECONDS))
        assertNotEquals(Thread.currentThread(), ranOn[1])
    }

    @Test fun `slow and failing tasks become null and the rest survive`() {
        val pool = newBoundedPool(3, 10)
        try {
            val tasks = listOf(
                Callable { "a" },
                Callable { Thread.sleep(3_000); "late" },
                Callable<String> { error("boom") },
                Callable { "d" },
            )
            val start = System.nanoTime()
            assertEquals(listOf("a", null, null, "d"), fetchAllOrNull(pool, tasks, 300))
            assertTrue((System.nanoTime() - start) / 1_000_000 < 2_000, "Deadline was ignored")
        } finally {
            pool.shutdownNow()
        }
    }
}
