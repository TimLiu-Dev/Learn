window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0014'] = {
  starter: String.raw`
sealed interface RunResult {
    data class Completed(val id: String) : RunResult
    data class Retrying(val id: String, val nextRunAt: Long) : RunResult
    data class Dead(val id: String, val error: String) : RunResult
}

data class DeadJob(val id: String, val failures: Int, val error: String)

// Order: earliest runAt, then highest priority, then first scheduled. O(log n) per operation.
class JobScheduler(private val maxRetries: Int, private val baseBackoffMs: Long) {
    val deadJobs: List<DeadJob> get() = TODO()
    // schedule: IllegalArgumentException if the id is already waiting or running
    fun schedule(id: String, runAt: Long, priority: Int = 0, action: () -> Unit) { TODO() }
    // cancel: O(1). true only if the job was still waiting.
    fun cancel(id: String): Boolean = TODO()
    // runNext: runs one due job, null if none. Failure k waits baseBackoffMs * 2^(k-1).
    // runNext: after more than maxRetries failures the job is dead.
    fun runNext(now: Long): RunResult? = TODO()
}
`,
  solution: String.raw`
import java.util.PriorityQueue

sealed interface RunResult {
    data class Completed(val id: String) : RunResult
    data class Retrying(val id: String, val nextRunAt: Long) : RunResult
    data class Dead(val id: String, val error: String) : RunResult
}

data class DeadJob(val id: String, val failures: Int, val error: String)

class JobScheduler(private val maxRetries: Int, private val baseBackoffMs: Long) {
    // Immutable: changing runAt while a job sits in the heap would corrupt the heap.
    private class Job(val id: String, val runAt: Long, val priority: Int, val seq: Long, val failures: Int, val action: () -> Unit)

    private val waiting = HashMap<String, Job>()
    private val running = HashSet<String>()
    private val heap = PriorityQueue<Job>(compareBy<Job> { it.runAt }.thenByDescending { it.priority }.thenBy { it.seq })
    private val dead = mutableListOf<DeadJob>()
    private var nextSeq = 0L

    val deadJobs: List<DeadJob> get() = synchronized(this) { dead.toList() }

    @Synchronized
    fun schedule(id: String, runAt: Long, priority: Int = 0, action: () -> Unit) {
        require(id !in waiting && id !in running) { "Job $id already exists" }
        enqueue(Job(id, runAt, priority, nextSeq++, 0, action))
    }

    @Synchronized
    fun cancel(id: String): Boolean = waiting.remove(id) != null // its heap entry is now stale

    fun runNext(now: Long): RunResult? {
        val job = claim(now) ?: return null
        val error = runCatching(job.action).exceptionOrNull() // never run user code under the lock
        return finish(job, error, now)
    }

    @Synchronized
    private fun claim(now: Long): Job? {
        while (heap.isNotEmpty() && waiting[heap.peek().id] !== heap.peek()) heap.poll() // skip cancelled
        if (heap.isEmpty() || heap.peek().runAt > now) return null
        return heap.poll().also { waiting.remove(it.id); running += it.id }
    }

    @Synchronized
    private fun finish(job: Job, error: Throwable?, now: Long): RunResult {
        running -= job.id
        if (error == null) return RunResult.Completed(job.id)
        val failures = job.failures + 1
        val message = error.message ?: error.toString()
        if (failures > maxRetries) {
            dead += DeadJob(job.id, failures, message)
            return RunResult.Dead(job.id, message)
        }
        val nextRunAt = now + (baseBackoffMs shl (failures - 1))
        enqueue(Job(job.id, nextRunAt, job.priority, job.seq, failures, job.action))
        return RunResult.Retrying(job.id, nextRunAt)
    }

    private fun enqueue(job: Job) {
        waiting[job.id] = job
        heap += job
    }
}
`,
  tests: String.raw`
fun main() {
    test("Due jobs run by time, priority, then insertion") {
        val s = JobScheduler(2, 1000); val ran = mutableListOf<String>()
        fun add(id: String, at: Long, p: Int) = s.schedule(id, at, p) { ran += id }
        add("low", 1000, 1); add("high", 1000, 9); add("low2", 1000, 1); add("early", 900, 0); add("later", 5000, 99)
        expectEquals(null, s.runNext(500))
        while (s.runNext(1000) != null) Unit
        expectEquals(listOf("early", "high", "low", "low2"), ran)
    }
    test("A cancelled job never runs and its id can be reused") {
        val s = JobScheduler(0, 1); var ran = ""
        s.schedule("j", 100) { ran += "old" }
        expectTrue(s.cancel("j"), "first cancel"); expectEquals(false, s.cancel("j"))
        s.schedule("j", 200) { ran += "new" }
        expectEquals(null, s.runNext(150), "stale heap entry must be skipped")
        s.runNext(200)
        expectEquals("new", ran)
    }
    test("Failures back off exponentially, then succeed") {
        val s = JobScheduler(2, 1000); var tries = 0
        s.schedule("j", 0) { if (++tries < 3) error("timeout") }
        expectEquals(RunResult.Retrying("j", 1100), s.runNext(100))
        expectEquals(null, s.runNext(1099))
        expectEquals(RunResult.Retrying("j", 3100), s.runNext(1100))
        expectEquals(RunResult.Completed("j"), s.runNext(3100))
    }
    test("A poison job is quarantined") {
        val s = JobScheduler(1, 500); s.schedule("p", 0) { error("bad data") }
        s.runNext(0)
        expectEquals(RunResult.Dead("p", "bad data"), s.runNext(500))
        expectEquals(listOf(DeadJob("p", 2, "bad data")), s.deadJobs)
    }
    test("Many workers run each job exactly once") {
        val s = JobScheduler(0, 1); val runs = java.util.concurrent.atomic.AtomicInteger()
        repeat(500) { s.schedule("j$it", 0) { runs.incrementAndGet() } }
        race(8) { while (s.runNext(0) != null) Unit }
        expectEquals(500, runs.get())
        expectThrows<IllegalArgumentException>("duplicate id") { s.schedule("x", 0) { }; s.schedule("x", 0) { } }
    }
}
`
};
