package mobile

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.*

class MiniLooperTest {
    private val looper = MiniLooper()
    private val log = CopyOnWriteArrayList<String>()

    @AfterTest fun stop() = looper.quitSafely()

    @Test fun `every task runs on the same background thread`() {
        val threads = ConcurrentHashMap.newKeySet<Thread>()
        val done = CountDownLatch(20)
        repeat(20) { looper.post { threads += Thread.currentThread(); done.countDown() } }
        assertTrue(done.await(2, TimeUnit.SECONDS))
        assertEquals(1, threads.size)
        assertFalse(Thread.currentThread() in threads)
    }

    @Test fun `runs by due time, then by arrival`() {
        val done = CountDownLatch(4)
        fun task(name: String) = Runnable { log += name; done.countDown() }
        looper.postDelayed(150, task("late"))
        looper.postDelayed(60, task("soon"))
        looper.post(task("first"))
        looper.post(task("second"))
        assertTrue(done.await(2, TimeUnit.SECONDS))
        assertEquals(listOf("first", "second", "soon", "late"), log)
    }

    @Test fun `removed callbacks never run`() {
        val task = Runnable { log += "removed" }
        looper.postDelayed(50, task)
        looper.removeCallbacks(task)
        Thread.sleep(120)
        assertEquals(emptyList(), log)
    }

    @Test fun `quitSafely finishes due work and drops the rest`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        looper.post { started.countDown(); release.await(2, TimeUnit.SECONDS); log += "running" }
        assertTrue(started.await(2, TimeUnit.SECONDS))
        looper.post { log += "due" }
        looper.postDelayed(5_000) { log += "future" }
        looper.quitSafely()
        assertFalse(looper.post { log += "too late" })
        release.countDown()
        looper.join(2_000)
        assertFalse(looper.isAlive)
        assertEquals(listOf("running", "due"), log)
    }
}
