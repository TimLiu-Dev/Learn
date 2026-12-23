package foundations

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Fixed threads, a bounded queue, and the caller helps out when both are full. */
fun newBoundedPool(threads: Int, queueSize: Int): ExecutorService = ThreadPoolExecutor(
    threads, threads, 0L, TimeUnit.MILLISECONDS,
    ArrayBlockingQueue(queueSize),
    ThreadPoolExecutor.CallerRunsPolicy(),
)

/** Results in task order. A task that fails or misses the deadline gives null. */
fun <T> fetchAllOrNull(pool: ExecutorService, tasks: List<Callable<T>>, timeoutMs: Long): List<T?> =
    pool.invokeAll(tasks, timeoutMs, TimeUnit.MILLISECONDS) // cancels whatever is late
        .map { future -> runCatching { future.get() }.getOrNull() }
