window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0007'] = {
  starter: String.raw`
enum class HoldStatus { HELD, CONFIRMED, RELEASED, EXPIRED }
data class Hold(val id: String, val quantity: Int, val expiresAt: Long, val status: HoldStatus)
class HoldInvalid(id: String, why: String) : IllegalStateException("Hold $id: $why")

// Invariant, under any number of threads: confirmed + held <= capacity.
// A hold expires when now >= expiresAt, and its units return to the pool.
class SeatInventory(private val capacity: Int) {
    fun available(now: Long): Int = TODO()
    // hold: null if not enough left. Same id while HELD or CONFIRMED returns the existing hold.
    fun hold(id: String, quantity: Int, ttlMs: Long, now: Long): Hold? = TODO()
    // confirm: safe to retry. HoldInvalid if unknown, released or expired.
    fun confirm(id: String, now: Long): Hold = TODO()
    fun release(id: String, now: Long): Boolean = TODO()
}
`,
  solution: String.raw`
import java.util.PriorityQueue

enum class HoldStatus { HELD, CONFIRMED, RELEASED, EXPIRED }
data class Hold(val id: String, val quantity: Int, val expiresAt: Long, val status: HoldStatus)
class HoldInvalid(id: String, why: String) : IllegalStateException("Hold $id: $why")

class SeatInventory(private val capacity: Int) {
    private val holds = HashMap<String, Hold>()
    private val byExpiry = PriorityQueue<Hold>(compareBy { it.expiresAt })
    private var used = 0 // held + confirmed units

    private fun expire(now: Long) {
        while (byExpiry.isNotEmpty() && byExpiry.peek().expiresAt <= now) {
            val old = byExpiry.poll()
            // Only if this exact hold is still current: the id may have been released and reused.
            if (holds[old.id] == old) {
                holds[old.id] = old.copy(status = HoldStatus.EXPIRED)
                used -= old.quantity
            }
        }
    }

    @Synchronized
    fun available(now: Long): Int { expire(now); return capacity - used }

    @Synchronized
    fun hold(id: String, quantity: Int, ttlMs: Long, now: Long): Hold? {
        require(quantity > 0 && ttlMs > 0) { "Quantity and TTL must be positive" }
        expire(now)
        holds[id]?.let { if (it.status == HoldStatus.HELD || it.status == HoldStatus.CONFIRMED) return it }
        if (capacity - used < quantity) return null
        val hold = Hold(id, quantity, now + ttlMs, HoldStatus.HELD)
        holds[id] = hold
        byExpiry += hold
        used += quantity
        return hold
    }

    @Synchronized
    fun confirm(id: String, now: Long): Hold {
        expire(now)
        val hold = holds[id] ?: throw HoldInvalid(id, "not found")
        return when (hold.status) {
            HoldStatus.CONFIRMED -> hold
            HoldStatus.HELD -> hold.copy(status = HoldStatus.CONFIRMED).also { holds[id] = it }
            else -> throw HoldInvalid(id, "is " + hold.status)
        }
    }

    @Synchronized
    fun release(id: String, now: Long): Boolean {
        expire(now)
        val hold = holds[id]?.takeIf { it.status == HoldStatus.HELD } ?: return false
        holds[id] = hold.copy(status = HoldStatus.RELEASED)
        used -= hold.quantity
        return true
    }
}
`,
  tests: String.raw`
fun main() {
    test("Holds use capacity and overselling is refused") {
        val s = SeatInventory(10)
        s.hold("a", 6, 5000, 0); s.hold("b", 4, 5000, 0)
        expectEquals(null, s.hold("c", 1, 5000, 0))
    }
    test("Expired units come back at the exact expiry time") {
        val s = SeatInventory(5); s.hold("a", 5, 1000, 0)
        expectEquals(0, s.available(999))
        expectEquals(5, s.available(1000))
        expectThrows<HoldInvalid>("confirm after expiry") { s.confirm("a", 1000) }
    }
    test("Retrying hold and confirm changes nothing") {
        val s = SeatInventory(4)
        s.hold("a", 2, 1000, 0); s.hold("a", 2, 1000, 10)
        expectEquals(2, s.available(10))
        s.confirm("a", 20); s.confirm("a", 30)
        expectEquals(2, s.available(99_999), "confirmed seats never expire")
    }
    test("A reused id is not expired by its old timer") {
        val s = SeatInventory(1)
        s.hold("a", 1, 1000, 0); s.release("a", 100)
        s.hold("a", 1, 5000, 200)
        expectEquals(0, s.available(1500), "new hold lasts until 5200")
        expectEquals(1, s.available(5200))
    }
    test("Many threads cannot oversell") {
        repeat(100) {
            val s = SeatInventory(10); val won = java.util.concurrent.atomic.AtomicInteger()
            race(8) { t -> repeat(5) { i -> if (s.hold("$t-$i", 1, 1000, 0) != null) won.incrementAndGet() } }
            expectEquals(10, won.get(), "seats sold")
        }
    }
}
`
};
