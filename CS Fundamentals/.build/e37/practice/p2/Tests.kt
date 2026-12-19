import org.junit.Assert.*
import org.junit.Test

class SchedulerTest {
    private fun steps(n: Int): suspend SequenceScope<String>.() -> Unit = { for (i in 0 until n) yield("$i") }

    @Test fun `tasks take turns one step at a time`() {
        val s = Scheduler()
        s.spawn("A", steps(3)); s.spawn("B", steps(1)); s.spawn("C", steps(2))
        assertEquals(listOf("A:0", "B:0", "C:0", "A:1", "C:1", "A:2"), s.run())
    }

    @Test fun `a quantum of 2 gives each task two steps per turn`() {
        val s = Scheduler(quantum = 2)
        s.spawn("A", steps(3)); s.spawn("B", steps(1)); s.spawn("C", steps(2))
        assertEquals(listOf("A:0", "A:1", "B:0", "C:0", "C:1", "A:2"), s.run())
    }

    @Test fun `a task that never yields logs nothing and is dropped`() {
        val s = Scheduler()
        var ran = false
        s.spawn("quiet") { ran = true }
        s.spawn("A", steps(1))
        assertEquals(listOf("A:0"), s.run())
        assertTrue("its body still ran", ran)
    }

    @Test fun `cooperative tasks share a buffer without a lock`() {
        val buf = ArrayDeque<Int>()
        val s = Scheduler()
        s.spawn("P") {
            for (i in 1..3) {
                while (buf.size == 1) yield("full")              // like pthread_cond_wait, but just yield
                buf.addLast(i); yield("put $i")
            }
        }
        s.spawn("C") {
            repeat(3) {
                while (buf.isEmpty()) yield("empty")
                yield("took ${buf.removeFirst()}")
            }
        }
        assertEquals(listOf("P:put 1", "C:took 1", "P:put 2", "C:took 2", "P:put 3", "C:took 3"), s.run())
    }
}
