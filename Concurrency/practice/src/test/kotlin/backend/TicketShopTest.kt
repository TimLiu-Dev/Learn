package backend

import foundations.race
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class TicketShopTest {
    private val shop = TicketShop(Db.source)

    @BeforeTest fun setUp() {
        Db.reset(
            "DROP TABLE IF EXISTS events, orders, jobs",
            "CREATE TABLE events(id INT PRIMARY KEY, seats INT NOT NULL)",
            "CREATE TABLE orders(id SERIAL PRIMARY KEY, event_id INT, buyer TEXT)",
            "CREATE TABLE jobs(id INT PRIMARY KEY, worker TEXT)",
            "INSERT INTO events VALUES (1, 20)",
            "INSERT INTO jobs SELECT g FROM generate_series(1, 200) g",
        )
    }

    @Test fun `never oversells`() {
        val sold = AtomicInteger()
        race(20) { i -> repeat(5) { if (shop.buy(1, "user-$i")) sold.incrementAndGet() } }
        assertEquals(20, sold.get())
        Db.source.tx { c ->
            assertEquals(listOf(0), c.ints("SELECT seats FROM events"))
            assertEquals(listOf(20), c.ints("SELECT count(*)::int FROM orders"))
        }
    }

    @Test fun `each job has one worker`() {
        val claimed = ConcurrentLinkedQueue<Int>()
        race(8) { w -> do { val got = shop.claimJobs("w$w", 5); claimed += got } while (got.isNotEmpty()) }
        assertEquals((1..200).toList(), claimed.sorted())
    }

    @Test fun `a busy worker does not block the others`() {
        Db.source.tx { c ->
            c.ints("SELECT id FROM jobs WHERE id <= 5 FOR UPDATE") // someone holds jobs 1 to 5
            race(1, seconds = 3) { assertEquals(listOf(6, 7), shop.claimJobs("w", 2).sorted()) }
        }
        assertEquals(listOf(6, 7), Db.source.tx { c -> c.ints("SELECT id FROM jobs WHERE worker = 'w' ORDER BY id") })
    }
}
