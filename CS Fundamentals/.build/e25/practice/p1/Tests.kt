import org.junit.Assert.assertEquals
import org.junit.Test

class PNCounterTest {
    private val start = PNCounter()

    @Test fun `increments and decrements on one phone`() {
        assertEquals(1L, start.increment("A").increment("A").decrement("A").value())
    }

    @Test fun `two phones each change the counter offline, then merge`() {
        val a = start.increment("A").increment("A")
        val b = start.decrement("B")
        assertEquals(1L, a.merge(b).value())
        assertEquals("merge is commutative", a.merge(b), b.merge(a))
    }

    @Test fun `merging the same state twice changes nothing`() {
        val a = start.increment("A").decrement("B")
        assertEquals("idempotent: a duplicated message is harmless", a, a.merge(a))
        assertEquals(a.merge(a).value(), a.value())
    }

    @Test fun `a decrement survives merging with an older copy`() {
        val synced = start.increment("A").increment("A")
        val newer = synced.decrement("A")                   // A removes one item later
        assertEquals("the older copy must not undo the decrement", 1L, newer.merge(synced).value())
    }

    @Test fun `merge is associative over three phones`() {
        val a = start.increment("A")
        val b = start.increment("B").decrement("B")
        val c = start.decrement("C").decrement("C")
        assertEquals(a.merge(b).merge(c), a.merge(b.merge(c)))
        assertEquals(-1L, a.merge(b).merge(c).value())
    }
}
