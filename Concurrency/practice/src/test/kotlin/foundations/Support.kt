package foundations

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.assertTrue

/** Starts all blocks at the same moment. Fails, instead of hanging, if they do not finish. */
fun race(threads: Int, seconds: Long = 10, block: (Int) -> Unit) {
    val go = CountDownLatch(1)
    val done = CountDownLatch(threads)
    repeat(threads) { i ->
        thread(isDaemon = true) {
            go.await()
            try { block(i) } finally { done.countDown() }
        }
    }
    go.countDown()
    assertTrue(done.await(seconds, TimeUnit.SECONDS), "Threads are stuck: deadlock or missed wake-up")
}
