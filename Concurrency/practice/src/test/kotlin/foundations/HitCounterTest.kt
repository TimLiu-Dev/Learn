package foundations

import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class HitCounterTest {
    @Test fun `no hit is lost`() {
        val counter = HitCounter()
        race(8) { repeat(20_000) { counter.hit("/home") } }
        assertEquals(160_000, counter.count("/home"))
        assertEquals(0, counter.count("/never"))
    }

    @Test fun `a coupon is claimed once`() {
        val counter = HitCounter()
        val wins = AtomicInteger()
        race(8) { repeat(2_000) { n -> if (counter.claim("coupon-$n")) wins.incrementAndGet() } }
        assertEquals(2_000, wins.get())
    }
}
