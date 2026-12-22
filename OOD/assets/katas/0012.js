window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0012'] = {
  starter: String.raw`
class CircuitOpen : RuntimeException("Circuit is open")
enum class CircuitState { CLOSED, OPEN, HALF_OPEN }

// CLOSED: opens after threshold consecutive failures.
// OPEN: throws CircuitOpen without calling the action, until cooldownMs has passed.
// HALF_OPEN: exactly one probe runs; everyone else gets CircuitOpen.
// Probe result decides: success closes, failure reopens with a fresh cooldown.
// Do not hold a lock while the action runs. Ignore results of calls begun before the trip.
class CircuitBreaker(private val threshold: Int, private val cooldownMs: Long, private val clock: () -> Long) {
    val state: CircuitState get() = TODO()
    fun <T> call(action: () -> T): T = TODO()
}
`,
  solution: String.raw`
class CircuitOpen : RuntimeException("Circuit is open")
enum class CircuitState { CLOSED, OPEN, HALF_OPEN }

class CircuitBreaker(private val threshold: Int, private val cooldownMs: Long, private val clock: () -> Long) {
    private val lock = Any()
    private var current = CircuitState.CLOSED
    private var failures = 0
    private var openedAt = 0L

    val state: CircuitState get() = synchronized(lock) { current }

    fun <T> call(action: () -> T): T {
        val isProbe = enter()
        val result = try {
            action() // outside the lock: a slow call must not block other callers
        } catch (e: Throwable) {
            finish(isProbe, succeeded = false)
            throw e
        }
        finish(isProbe, succeeded = true)
        return result
    }

    /** Returns true if this call is the half-open probe. */
    private fun enter(): Boolean = synchronized(lock) {
        when (current) {
            CircuitState.CLOSED -> false
            CircuitState.HALF_OPEN -> throw CircuitOpen() // the probe is already running
            CircuitState.OPEN -> {
                if (clock() - openedAt < cooldownMs) throw CircuitOpen()
                current = CircuitState.HALF_OPEN
                true
            }
        }
    }

    private fun finish(isProbe: Boolean, succeeded: Boolean) = synchronized(lock) {
        if (!isProbe && current != CircuitState.CLOSED) return@synchronized
        if (succeeded) {
            failures = 0
            current = CircuitState.CLOSED
        } else if (isProbe || ++failures >= threshold) {
            failures = 0
            current = CircuitState.OPEN
            openedAt = clock()
        }
    }
}
`,
  tests: String.raw`
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

fun CircuitBreaker.fail() = expectThrows<IllegalStateException>("action error passes through") { call { throw IllegalStateException("down") } }

fun main() {
    test("Opens after consecutive failures and stops calling") {
        val cb = CircuitBreaker(2, 1000) { 0 }
        cb.fail(); cb.call { "ok" }; cb.fail()
        expectEquals(CircuitState.CLOSED, cb.state, "a success resets the count")
        cb.fail()
        expectEquals(CircuitState.OPEN, cb.state)
        var called = false
        expectThrows<CircuitOpen>("open circuit") { cb.call { called = true } }
        expectEquals(false, called)
    }
    test("A probe closes on success and reopens on failure") {
        var now = 0L; val cb = CircuitBreaker(1, 1000) { now }
        cb.fail(); now = 1000; cb.fail()
        expectEquals(CircuitState.OPEN, cb.state)
        now = 1999
        expectThrows<CircuitOpen>("fresh cooldown") { cb.call { } }
        now = 2000
        expectEquals("ok", cb.call { "ok" })
        expectEquals(CircuitState.CLOSED, cb.state)
    }
    test("Only one thread probes a half-open circuit") {
        var now = 0L; val cb = CircuitBreaker(1, 1000) { now }
        cb.fail(); now = 5000
        val probes = AtomicInteger(); val rejected = AtomicInteger(); val allTried = CountDownLatch(7)
        race(8) {
            try { cb.call { probes.incrementAndGet(); allTried.await(2, java.util.concurrent.TimeUnit.SECONDS) } }
            catch (e: CircuitOpen) { rejected.incrementAndGet(); allTried.countDown() }
        }
        expectEquals(1 to 7, probes.get() to rejected.get(), "probes to rejected")
    }
    test("A late success from before the trip does not close it") {
        val cb = CircuitBreaker(1, 1000) { 0 }
        val started = CountDownLatch(1); val finish = CountDownLatch(1)
        val old = thread(isDaemon = true) { cb.call { started.countDown(); finish.await() } }
        started.await(2, java.util.concurrent.TimeUnit.SECONDS)
        cb.fail(); finish.countDown(); old.join(2000)
        expectEquals(CircuitState.OPEN, cb.state)
    }
}
`
};
