window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0005'] = {
  starter: String.raw`
// These tests use real threads. Correct-looking code without locks will fail them.

class Account(val id: String, initialCents: Long) {
    val balance: Long get() = TODO()
}

// transfer: false if funds are short. IllegalArgumentException for a self-transfer or amount <= 0.
// Must not deadlock when A->B and B->A run together, and must never create or lose money.
fun transfer(from: Account, to: Account, cents: Long): Boolean = TODO()

// One owner at a time, until the lease expires (now >= expiresAt). The owner may renew.
class LeaseRegistry {
    fun acquire(key: String, owner: String, ttlMs: Long, now: Long): Boolean = TODO()
    fun release(key: String, owner: String): Boolean = TODO()
}
`,
  solution: String.raw`
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class Account(val id: String, initialCents: Long) {
    internal val lock = ReentrantLock()
    internal var cents = initialCents // guarded by lock
    val balance: Long get() = lock.withLock { cents }
}

fun transfer(from: Account, to: Account, cents: Long): Boolean {
    require(cents > 0) { "Amount must be positive" }
    require(from.id != to.id) { "Self-transfer" }
    // Same global order for every caller, so no circular wait is possible.
    val (first, second) = if (from.id < to.id) from to to else to to from
    first.lock.withLock {
        second.lock.withLock {
            if (from.cents < cents) return false
            from.cents -= cents
            to.cents += cents
            return true
        }
    }
}

class LeaseRegistry {
    private data class Lease(val owner: String, val expiresAt: Long)
    private val leases = HashMap<String, Lease>()

    @Synchronized
    fun acquire(key: String, owner: String, ttlMs: Long, now: Long): Boolean {
        val current = leases[key]
        if (current != null && current.expiresAt > now && current.owner != owner) return false
        leases[key] = Lease(owner, now + ttlMs)
        return true
    }

    @Synchronized
    fun release(key: String, owner: String): Boolean {
        if (leases[key]?.owner != owner) return false
        leases.remove(key)
        return true
    }
}
`,
  tests: String.raw`
fun main() {
    test("Transfer moves money or refuses") {
        val a = Account("a", 500); val b = Account("b", 200)
        expectTrue(transfer(a, b, 300), "should transfer")
        expectEquals(false, transfer(a, b, 900))
        expectEquals(200L to 500L, a.balance to b.balance)
    }
    test("Self-transfer and bad amounts are rejected") {
        val a = Account("a", 500)
        expectThrows<IllegalArgumentException>("self") { transfer(a, a, 1) }
        expectThrows<IllegalArgumentException>("zero") { transfer(a, Account("b", 0), 0) }
        expectEquals(500L, a.balance)
    }
    test("Opposite transfers neither deadlock nor lose money") {
        val a = Account("a", 1_000_000); val b = Account("b", 1_000_000)
        race(8) { i -> repeat(5000) { if (i % 2 == 0) transfer(a, b, 1) else transfer(b, a, 1) } }
        expectEquals(2_000_000L, a.balance + b.balance, "total money")
    }
    test("Exactly one of many threads gets the lease") {
        repeat(200) {
            val r = LeaseRegistry(); val wins = java.util.concurrent.atomic.AtomicInteger()
            race(4) { i -> if (r.acquire("k", "w$i", 1000, 0)) wins.incrementAndGet() }
            expectEquals(1, wins.get(), "winners")
        }
    }
    test("Leases expire, renew, and release only for the owner") {
        val r = LeaseRegistry()
        expectTrue(r.acquire("k", "a", 1000, 0), "free lease")
        expectEquals(false, r.acquire("k", "b", 1000, 999))
        expectTrue(r.acquire("k", "a", 1000, 500), "owner renews")
        expectEquals(false, r.release("k", "b"))
        expectTrue(r.acquire("k", "b", 1000, 1500), "expired lease is free")
    }
}
`
};
