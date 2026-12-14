import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockManagerTest {
    @Test fun `shared locks share, exclusive locks don't`() {
        assertTrue("S next to S", canGrant(mapOf(1 to Mode.S), 2, Mode.S))
        assertFalse("S next to X", canGrant(mapOf(1 to Mode.X), 2, Mode.S))
        assertFalse("X next to S", canGrant(mapOf(1 to Mode.S), 2, Mode.X))
        assertTrue("anything on a free key", canGrant(emptyMap(), 2, Mode.X))
    }

    @Test fun `your own lock never blocks you`() {
        assertTrue("re-read under my own X", canGrant(mapOf(1 to Mode.X), 1, Mode.S))
        assertTrue("upgrade S to X when I'm the only holder", canGrant(mapOf(1 to Mode.S), 1, Mode.X))
        assertFalse("upgrade while someone else shares it", canGrant(mapOf(1 to Mode.S, 2 to Mode.S), 1, Mode.X))
    }

    @Test fun `no cycle means no deadlock`() {
        assertNull(findCycle(mapOf(1 to setOf(2), 2 to setOf(3))))
        assertNull(findCycle(emptyMap()))
    }

    @Test fun `two transactions waiting for each other`() {
        assertEquals(setOf(1, 2), findCycle(mapOf(1 to setOf(2), 2 to setOf(1)))?.toSet())
    }

    @Test fun `a longer cycle that doesn't include the first node`() {
        val g = mapOf(5 to setOf(1), 1 to setOf(2), 2 to setOf(3), 3 to setOf(1))   // 5 waits, but isn't in the loop
        assertEquals(setOf(1, 2, 3), findCycle(g)?.toSet())
    }

    @Test fun `the youngest transaction is the victim`() {
        assertEquals(7, victim(listOf(3, 7, 4)))
    }
}
