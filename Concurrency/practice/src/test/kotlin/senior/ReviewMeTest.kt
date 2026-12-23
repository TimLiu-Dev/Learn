package senior

import foundations.race
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.*

class ReviewMeTest {
    @Test fun `each price is fetched once`() {
        val fetches = AtomicInteger()
        val board = PriceBoard { fetches.incrementAndGet(); Thread.sleep(20); 10 }
        race(10) { board.price("tea") }
        assertEquals(1, fetches.get())
    }

    @Test fun `no raise is lost`() {
        val board = PriceBoard { 0 }
        board.price("tea")
        race(8) { repeat(5_000) { board.raise("tea") } }
        assertEquals(40_000, board.price("tea"))
    }

    @Test fun `a listener may wait for another thread that adds a listener`() {
        val board = PriceBoard { 0 }
        val ok = CountDownLatch(1)
        board.onChange { _, _ ->
            thread(isDaemon = true) { board.onChange { _, _ -> }; ok.countDown() }
            assertTrue(ok.await(1, TimeUnit.SECONDS), "A lock is held while listeners run")
        }
        board.raise("tea")
    }

    @Test fun `finds every cheap product`() {
        val board = PriceBoard { it.toInt() % 10 }
        val products = List(20_000) { "$it" }
        assertEquals(10_000, board.cheaperThan(products, 5).size)
    }
}
