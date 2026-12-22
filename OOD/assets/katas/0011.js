window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0011'] = {
  starter: String.raw`
// Starts full. Refills from elapsed time, no timers. Clock going backwards changes nothing.
// Must be safe without external locking: many threads call tryAcquire at once.
class TokenBucket(private val capacity: Double, refillPerSec: Double, startMs: Long) {
    fun tryAcquire(cost: Double, nowMs: Long): Boolean = TODO()
}

// One bucket per tenant, at most maxTenants tracked; the least recently used goes first.
class RateLimiter(private val maxTenants: Int, private val capacity: Double, private val refillPerSec: Double) {
    val trackedTenants: Int get() = TODO()
    fun allow(tenant: String, nowMs: Long, cost: Double = 1.0): Boolean = TODO()
}
`,
  solution: String.raw`
import java.util.concurrent.atomic.AtomicReference

class TokenBucket(private val capacity: Double, refillPerSec: Double, startMs: Long) {
    init { require(capacity > 0 && refillPerSec > 0) { "Limits must be positive" } }

    // Tokens and timestamp change together, so they live in one immutable value.
    private data class State(val tokens: Double, val atMs: Long)
    private val perMs = refillPerSec / 1000
    private val state = AtomicReference(State(capacity, startMs))

    fun tryAcquire(cost: Double, nowMs: Long): Boolean {
        require(cost > 0) { "Cost must be positive" }
        while (true) {
            val current = state.get()
            val elapsed = (nowMs - current.atMs).coerceAtLeast(0)
            val tokens = (current.tokens + elapsed * perMs).coerceAtMost(capacity)
            if (tokens < cost) return false
            if (state.compareAndSet(current, State(tokens - cost, maxOf(nowMs, current.atMs)))) return true
        }
    }
}

class RateLimiter(private val maxTenants: Int, private val capacity: Double, private val refillPerSec: Double) {
    init { require(maxTenants > 0) { "maxTenants must be positive" } }

    private val buckets = object : LinkedHashMap<String, TokenBucket>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TokenBucket>?) = size > maxTenants
    }

    val trackedTenants: Int get() = synchronized(buckets) { buckets.size }

    fun allow(tenant: String, nowMs: Long, cost: Double = 1.0): Boolean {
        // The lock covers only the map lookup; the bucket itself is lock-free.
        val bucket = synchronized(buckets) { buckets.getOrPut(tenant) { TokenBucket(capacity, refillPerSec, nowMs) } }
        return bucket.tryAcquire(cost, nowMs)
    }
}
`,
  tests: String.raw`
fun main() {
    test("A burst drains the bucket, then time refills it") {
        val b = TokenBucket(5.0, 1.0, 0)
        expectTrue(b.tryAcquire(5.0, 0), "burst up to capacity")
        expectEquals(false, b.tryAcquire(1.0, 0))
        expectTrue(b.tryAcquire(2.0, 2000), "2 tokens after 2s")
        expectEquals(false, b.tryAcquire(1.0, 2000))
    }
    test("Refill stops at capacity and ignores a clock going back") {
        val b = TokenBucket(3.0, 1.0, 5000)
        expectEquals(false, b.tryAcquire(4.0, 999_999))
        expectTrue(b.tryAcquire(3.0, 4000), "older timestamp must not drain tokens")
    }
    test("Threads together never get more than capacity") {
        repeat(50) {
            val b = TokenBucket(100.0, 1.0, 0); val ok = java.util.concurrent.atomic.AtomicInteger()
            race(8) { repeat(50) { if (b.tryAcquire(1.0, 0)) ok.incrementAndGet() } }
            expectEquals(100, ok.get(), "requests allowed")
        }
    }
    test("Tenants are separate, and the map stays bounded") {
        val r = RateLimiter(2, 1.0, 1.0)
        expectTrue(r.allow("a", 0), "a's first"); expectTrue(r.allow("b", 0), "b's first")
        expectEquals(false, r.allow("a", 0), "a is spent and now most recent")
        r.allow("c", 0)
        expectEquals(2, r.trackedTenants)
        expectEquals(false, r.allow("a", 0), "a must have been kept; b was the oldest")
    }
}
`
};
