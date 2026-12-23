package foundations

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Fixed threads, a bounded queue, and the caller helps out when both are full. */
fun newBoundedPool(threads: Int, queueSize: Int): ExecutorService =
    Executors.newFixedThreadPool(threads) // TODO: this queue is unbounded

/** Results in task order. A task that fails or misses the deadline gives null. */
fun <T> fetchAllOrNull(pool: ExecutorService, tasks: List<Callable<T>>, timeoutMs: Long): List<T?> =
    tasks.map { pool.submit(it) }.map { it.get() } // TODO: no deadline, and one failure loses everything
