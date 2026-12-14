package ledger

import java.nio.file.Path
import java.util.Random
import java.util.concurrent.Executors
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class LedgerTest {
    @TempDir
    lateinit var tmp: Path
    private lateinit var ledger: Ledger

    @BeforeTest
    fun setUp() {
        val db = Db(tmp.resolve("test.db"))
        Migrations.migrate(db)
        ledger = Ledger(db)
    }

    private fun open(currency: String, balance: Long) = ledger.createAccount(NewAccount("owner", currency, balance)).id
    private fun balance(id: Long) = ledger.account(id)!!.balance

    @Test
    fun `a transfer moves money and keeps the total`() {
        val a = open("EUR", 10_000)
        val b = open("EUR", 500)
        val done = assertIs<TransferResult.Done>(ledger.transfer("k1", TransferRequest(a, b, 2_500, "rent")))
        assertEquals("rent", done.transfer.memo)
        assertEquals(7_500, balance(a))
        assertEquals(3_000, balance(b))
        assertEquals(mapOf("EUR" to 10_500L), ledger.audit().totals)
    }

    @Test
    fun `refuses to overdraw and changes nothing`() {
        val a = open("EUR", 100)
        val b = open("EUR", 0)
        assertEquals(TransferResult.InsufficientFunds(100), ledger.transfer("k1", TransferRequest(a, b, 101, null)))
        assertEquals(100, balance(a))
        assertEquals(0, ledger.audit().transfers)
    }

    @Test
    fun `refuses mixed currencies and unknown accounts`() {
        val eur = open("EUR", 100)
        val usd = open("USD", 100)
        assertIs<TransferResult.CurrencyMismatch>(ledger.transfer("k1", TransferRequest(eur, usd, 1, null)))
        assertEquals(TransferResult.UnknownAccount("to", 999), ledger.transfer("k2", TransferRequest(eur, 999, 1, null)))
    }

    @Test
    fun `same key and request replays, same key and other request is refused`() {
        val a = open("EUR", 1_000)
        val b = open("EUR", 0)
        val first = ledger.transfer("k", TransferRequest(a, b, 100, null)) as TransferResult.Done
        val again = ledger.transfer("k", TransferRequest(a, b, 100, null)) as TransferResult.Done
        assertEquals(first.transfer, again.transfer)
        assertTrue(again.replayed)
        assertEquals(TransferResult.KeyReused, ledger.transfer("k", TransferRequest(a, b, 200, null)))
        assertEquals(900, balance(a))
    }

    @Test
    fun `concurrent transfers neither lose updates nor overdraw`() {
        val acc = LongArray(5) { open("EUR", 1_000) }
        Executors.newFixedThreadPool(8).use { pool ->
            val futures = (0 until 8).map { thread ->
                pool.submit {
                    val rnd = Random(thread.toLong())
                    repeat(50) { i ->
                        val from = rnd.nextInt(acc.size)
                        val to = (from + 1 + rnd.nextInt(acc.size - 1)) % acc.size
                        ledger.transfer("$thread-$i", TransferRequest(acc[from], acc[to], 1L + rnd.nextInt(300), null))
                    }
                }
            }
            futures.forEach { it.get() }                       // rethrows SQLITE_BUSY or any other failure
        }
        assertEquals(mapOf("EUR" to 5_000L), ledger.audit().totals)
        acc.forEach { assertTrue(balance(it) >= 0) }
    }

    @Test
    fun `keyset pages have no duplicates while new transfers arrive`() {
        val a = open("EUR", 1_000_000)
        val b = open("EUR", 0)
        repeat(20) { ledger.transfer("old-$it", TransferRequest(a, b, 1, null)) }
        val seen = mutableSetOf<Long>()
        var after: Long? = null
        var fresh = 0
        while (true) {
            val page = ledger.transfers(null, after, 3)!!
            page.items.forEach { assertTrue(seen.add(it.id), "seen twice: ${it.id}") }
            after = page.next?.toLong() ?: break
            ledger.transfer("new-${fresh++}", TransferRequest(a, b, 1, null))   // lands at the front
        }
        assertEquals(20, seen.size)
    }

    @Test
    fun `the last page has no next cursor`() {
        val a = open("EUR", 100)
        val b = open("EUR", 0)
        ledger.transfer("k", TransferRequest(a, b, 1, null))
        assertNull(ledger.transfers(a, null, 5)!!.next)
    }
}
