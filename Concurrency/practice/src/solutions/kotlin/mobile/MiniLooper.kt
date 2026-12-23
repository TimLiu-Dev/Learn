package mobile

import java.util.PriorityQueue
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

/** A HandlerThread in 40 lines: one thread, one queue ordered by due time. */
class MiniLooper {
    private class Message(val dueNanos: Long, val order: Long, val task: Runnable)

    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private val queue = PriorityQueue<Message>(compareBy({ it.dueNanos }, { it.order }))
    private var nextOrder = 0L
    private var quitting = false
    private val worker = thread(isDaemon = true, name = "mini-looper") {
        while (true) (next() ?: break).run()
    }

    fun post(task: Runnable): Boolean = postDelayed(0, task)

    /** Returns false, and drops the task, after quitSafely(). */
    fun postDelayed(delayMs: Long, task: Runnable): Boolean = lock.withLock {
        if (quitting) return false
        queue += Message(System.nanoTime() + delayMs * 1_000_000, nextOrder++, task)
        changed.signal()
        true
    }

    fun removeCallbacks(task: Runnable) {
        lock.withLock { queue.removeIf { it.task === task } }
    }

    /** Tasks already due still run. Later ones are dropped. */
    fun quitSafely() {
        lock.withLock {
            val now = System.nanoTime()
            queue.removeIf { it.dueNanos > now }
            quitting = true
            changed.signal()
        }
    }

    fun join(ms: Long) = worker.join(ms)
    val isAlive get() = worker.isAlive

    /** Waits for the next due task, or returns null when quitting. */
    private fun next(): Runnable? = lock.withLock {
        while (true) {
            val head = queue.peek()
            if (head == null) {
                if (quitting) return null
                changed.await()
                continue
            }
            val wait = head.dueNanos - System.nanoTime()
            if (wait <= 0) return queue.remove().task
            changed.awaitNanos(wait)
        }
        @Suppress("UNREACHABLE_CODE") null
    }
}
