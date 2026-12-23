package foundations

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread
import kotlin.test.*

class BoundedBufferTest {
    @Test fun `take waits for an item`() {
        val buffer = BoundedBuffer<String>(1)
        var got: String? = null
        val taker = thread(isDaemon = true) { got = buffer.take() }
        taker.join(100)
        assertTrue(taker.isAlive, "take() should wait while empty")
        buffer.put("hello")
        taker.join(1_000)
        assertEquals("hello", got)
    }

    @Test fun `put waits for space`() {
        val buffer = BoundedBuffer<Int>(1)
        buffer.put(1)
        val putter = thread(isDaemon = true) { buffer.put(2) }
        putter.join(100)
        assertTrue(putter.isAlive, "put() should wait while full")
        assertEquals(1, buffer.take())
        putter.join(1_000)
        assertFalse(putter.isAlive, "take() should wake the waiting put()")
    }

    @Test fun `many producers and consumers lose nothing`() {
        val buffer = BoundedBuffer<Int>(2)
        val seen = ConcurrentLinkedQueue<Int?>()
        race(8) { i -> repeat(1_000) { n -> if (i < 4) buffer.put(i * 1_000 + n) else seen.add(buffer.take()) } }
        assertEquals((0 until 4_000).toList(), seen.filterNotNull().sorted())
    }
}
