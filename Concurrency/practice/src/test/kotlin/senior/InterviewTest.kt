package senior

import foundations.race
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class InterviewTest {
    @Test fun `all five philosophers eat`() {
        val table = Table(5)
        val meals = AtomicInteger()
        race(5, 10) { seat -> repeat(50) { table.eat(seat) { meals.incrementAndGet() } } }
        assertEquals(250, meals.get())
    }

    @Test fun `the least recently used entry goes first`() {
        val cache = Lru<String, Int>(2)
        cache.put("a", 1); cache.put("b", 2); cache.get("a"); cache.put("c", 3)
        assertEquals(listOf(1, null, 3), listOf("a", "b", "c").map(cache::get))
    }

    @Test fun `the cache survives many threads`() {
        val cache = Lru<Int, Int>(100)
        race(8, 20) { t -> repeat(20_000) { val k = (it * 31 + t) % 500; if (cache.get(k) == null) cache.put(k, k) } }
        assertEquals(100, cache.size)
    }

    @Test fun `letters come in order`() {
        val out = StringBuffer()
        val printer = Printer(3)
        race(3) { worker -> repeat(10) { printer.print(worker) { out.append("ABC"[worker]) } } }
        assertEquals("ABC".repeat(10), out.toString())
    }
}
