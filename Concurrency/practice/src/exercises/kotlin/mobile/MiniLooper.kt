package mobile

import kotlin.concurrent.thread

/** A HandlerThread: one thread, one queue ordered by due time. */
class MiniLooper {
    // TODO: add a lock, a condition and a PriorityQueue ordered by (due time, arrival)
    private val worker = thread(isDaemon = true, name = "mini-looper") {
        // TODO: loop: wait for the next due task, run it, stop when quitting
    }

    fun post(task: Runnable): Boolean = postDelayed(0, task)

    /** Returns false, and drops the task, after quitSafely(). */
    fun postDelayed(delayMs: Long, task: Runnable): Boolean {
        task.run() // TODO: this runs on the caller's thread, right now
        return true
    }

    fun removeCallbacks(task: Runnable) {
        // TODO
    }

    /** Tasks already due still run. Later ones are dropped. */
    fun quitSafely() {
        // TODO
    }

    fun join(ms: Long) = worker.join(ms)
    val isAlive get() = worker.isAlive
}
