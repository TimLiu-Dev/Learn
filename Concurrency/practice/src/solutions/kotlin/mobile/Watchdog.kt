package mobile

import java.util.concurrent.Executor
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Calls onStall once each time [main] does not answer within [limitMs]. */
class Watchdog(
    private val main: Executor,
    private val limitMs: Long,
    private val onStall: () -> Unit,
) : AutoCloseable {
    private val worker = thread(isDaemon = true, name = "watchdog") {
        try {
            while (true) {
                val answered = Semaphore(0)
                main.execute { answered.release() }
                if (!answered.tryAcquire(limitMs, TimeUnit.MILLISECONDS)) {
                    onStall()
                    answered.acquire() // same stall: wait for it to end before pinging again
                }
                Thread.sleep(limitMs / 4)
            }
        } catch (e: InterruptedException) {
            // closed
        }
    }

    override fun close() = worker.interrupt()
}
