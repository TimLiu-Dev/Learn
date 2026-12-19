import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class TwoStackQueueTest {
    @Test fun `first in, first out`() {
        val q = TwoStackQueue<String>()
        q.enqueue("a"); q.enqueue("b"); q.enqueue("c")
        assertEquals("a", q.dequeue())
        q.enqueue("d")
        assertEquals(listOf("b", "c", "d"), List(3) { q.dequeue() })
        assertEquals(0, q.size)
    }

    @Test fun `an empty queue throws NoSuchElementException`() {
        val q = TwoStackQueue<Int>()
        assertThrows(NoSuchElementException::class.java) { q.dequeue() }
        q.enqueue(1); q.dequeue()
        assertThrows(NoSuchElementException::class.java) { q.dequeue() }
    }

    @Test fun `each element costs exactly 4 moves once it has left`() {
        val q = TwoStackQueue<Int>()
        repeat(1000) { q.enqueue(it) }
        repeat(1000) { q.dequeue() }
        assertEquals("1000 enqueues then 1000 dequeues", 4000L, q.moves)
    }

    @Test fun `moves never exceed 4 per enqueue, on random mixes`() {
        val rnd = Random(34)
        val q = TwoStackQueue<Int>()
        val model = java.util.ArrayDeque<Int>()
        var enqueues = 0L
        repeat(20_000) { i ->
            if (model.isEmpty() || rnd.nextInt(3) > 0) { q.enqueue(i); model.addLast(i); enqueues++ }
            else assertEquals("op $i", model.removeFirst(), q.dequeue())
            assertTrue("after op $i: ${q.moves} moves for $enqueues enqueues", q.moves <= 4 * enqueues)
        }
    }
}
