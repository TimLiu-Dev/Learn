import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LockFreeStackTest {
    @Test fun `last in, first out`() {
        val s = LockFreeStack<String>()
        s.push("a"); s.push("b"); s.push("c")
        assertEquals(listOf("c", "b", "a"), listOf(s.pop(), s.pop(), s.pop()))
    }

    @Test fun `pop on an empty stack returns null`() {
        val s = LockFreeStack<Int>()
        assertNull(s.pop())
        s.push(1); s.pop()
        assertNull("empty again after one push and one pop", s.pop())
    }

    @Test fun `two threads pushing lose nothing`() {
        val s = LockFreeStack<Int>()
        val threads = List(2) { t -> Thread { for (i in 0 until 20_000) s.push(t * 100_000 + i) } }
        threads.forEach { it.start() }; threads.forEach { it.join() }
        val all = generateSequence { s.pop() }.toList()
        assertEquals("count", 40_000, all.size)
        assertEquals("distinct", 40_000, all.toSet().size)
    }

    @Test fun `each thread's own values come out newest first`() {
        val s = LockFreeStack<Int>()
        val threads = List(2) { t -> Thread { for (i in 0 until 10_000) s.push(t * 100_000 + i) } }
        threads.forEach { it.start() }; threads.forEach { it.join() }
        val all = generateSequence { s.pop() }.toList()
        for (t in 0..1) {
            val mine = all.filter { it / 100_000 == t }
            assertEquals("thread $t", mine.sortedDescending(), mine)
        }
    }
}
