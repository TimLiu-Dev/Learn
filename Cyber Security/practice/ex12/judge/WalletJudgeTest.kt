package ex12

import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** A new database for each test, and real threads. */
class WalletJudgeTest {
    private val database = Database(UUID.randomUUID().toString())
    private var limitService: (String) -> Long = { 9_000 }
    private val wallet = Wallet(database) { limitService(it) }
    private fun key() = UUID.randomUUID().toString()

    /** Starts [n] requests at the same moment and returns the successful results. */
    private fun <T> atOnce(n: Int, request: (Int) -> T): List<T> {
        val start = CyclicBarrier(n)
        return Executors.newFixedThreadPool(n).use { pool ->
            pool.invokeAll(List(n) { i -> Callable { start.await(); runCatching { request(i) } } }).map { it.get() }.filter { it.isSuccess }.map { it.getOrThrow() }
        }
    }

    @Test
    fun `honest use works`() {
        wallet.redeem("ana", "SUMMER20")
        assertEquals(12_000, wallet.balance("ana"))
        wallet.pay("ana", "ben", 4_500, key())
        assertEquals(7_500 to 5_000L, wallet.balance("ana").toInt() to wallet.balance("ben"))
        assertThrows(Refused::class.java) { wallet.pay("ben", "ana", 5_001, key()) }
        assertThrows(Refused::class.java) { wallet.pay("ana", "ben", 9_001, key()) }
    }

    @Test
    fun `attack - redeem a voucher 20 times at once`() {
        repeat(3) { round ->
            val w = Wallet(Database(UUID.randomUUID().toString()), Limits { 9_000 })
            atOnce(20) { w.redeem("ana", "SUMMER20") }
            assertEquals(12_000, w.balance("ana"), "Round ${round + 1}: a voucher for 20 euros paid out more than once")
        }
    }

    @Test
    fun `attack - spend the same money 20 times at once`() {
        atOnce(20) { wallet.pay("ana", "ben", 6_000, key()) }
        assertEquals(4_000, wallet.balance("ana"), "Ana had 100 euros and paid 60 euros more than once")
        assertEquals(10_500, wallet.balance("ana") + wallet.balance("ben"), "Money appeared or disappeared")
    }

    @Test
    fun `a repeated request pays once`() {
        val key = key()
        val first = wallet.pay("ana", "ben", 1_000, key)
        assertEquals(first, runCatching { wallet.pay("ana", "ben", 1_000, key) }.getOrElse { error("The repetition failed: $it") }, "The repetition must return the first payment")
        assertEquals(9_000, wallet.balance("ana"), "Ana paid twice for one tap")
        assertThrows(Refused::class.java, { wallet.pay("ana", "ben", 2_000, key) }, "The same key with another amount")
        wallet.pay("ben", "ana", 100, key) // Ben may use the same key by chance
    }

    @Test
    fun `a repeated request at the same moment pays once`() {
        val key = key()
        val ids = atOnce(10) { wallet.pay("ana", "ben", 1_000, key) }
        assertEquals(9_000, wallet.balance("ana"), "Ana paid more than once for one tap")
        assertEquals(1, ids.toSet().size, "All requests should return the same payment")
    }

    @Test
    fun `attack - pay while the limit service is down`() {
        limitService = { error("timeout") }
        assertThrows(Refused::class.java) { wallet.pay("ana", "ben", 9_500, key()) }
        assertEquals(10_000, wallet.balance("ana"))
    }

    @Test
    fun `attack - strange payments`() {
        for (cents in listOf(-500L, 0L, Long.MIN_VALUE)) assertThrows(Refused::class.java, { wallet.pay("ana", "ben", cents, key()) }, "$cents cents")
        assertThrows(Refused::class.java, { wallet.pay("ana", "ana", 100, key()) }, "Ana pays Ana")
        assertThrows(Refused::class.java, { wallet.pay("ana", "nobody", 100, key()) }, "An unknown receiver")
        assertEquals(10_000, wallet.balance("ana"), "Money disappeared after a refused payment")
    }

    @Test
    fun `split loses no cent`() {
        for (cents in listOf(1000L, 1L, 0L, 9999L, 9_007_199_254_740_993L)) for (people in 1..7) {
            val parts = wallet.split(cents, people)
            assertEquals(cents, parts.sum(), "$cents cents for $people people: $parts")
            assertTrue(parts.size == people && parts.max() - parts.min() <= 1, "Not fair: $parts")
        }
    }
}
