import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PivotTest {
    private val alice = Txn(1, start = 1, commit = 3, reads = setOf("alice", "bob"), writes = setOf("alice"))
    private val bob = Txn(2, start = 1, commit = 4, reads = setOf("alice", "bob"), writes = setOf("bob"))

    @Test fun `overlapping lifetimes are concurrent`() {
        assertTrue(concurrent(Txn(1, 1, 5, setOf(), setOf()), Txn(2, 3, null, setOf(), setOf())))
        assertFalse("committed at 2, the other started at 3", concurrent(Txn(1, 1, 2, setOf(), setOf()), Txn(2, 3, null, setOf(), setOf())))
        assertFalse("committed at 3, the other's snapshot is 3: it sees the commit", concurrent(Txn(1, 1, 3, setOf(), setOf()), Txn(2, 3, 9, setOf(), setOf())))
        assertFalse("a transaction is not concurrent with itself", concurrent(alice, alice))
    }

    @Test fun `the doctors make a two-way rw cycle`() {
        assertTrue("alice read bob, which bob wrote", rw(alice, bob))
        assertTrue("bob read alice, which alice wrote", rw(bob, alice))
        assertEquals(listOf(1, 2), pivots(listOf(alice, bob)))
    }

    @Test fun `one after the other is not a conflict`() {
        val later = bob.copy(start = 3, commit = 6)               // started after alice committed: sees her write
        assertEquals(emptyList<Int>(), pivots(listOf(alice, later)))
    }

    @Test fun `disjoint transactions have no edges`() {
        val x = Txn(1, 1, 3, setOf("x"), setOf("x")); val y = Txn(2, 1, 4, setOf("y"), setOf("y"))
        assertEquals(emptyList<Int>(), pivots(listOf(x, y)))
    }

    @Test fun `in a chain of three only the middle one is the pivot`() {
        val t1 = Txn(1, 1, null, setOf("x"), setOf())
        val t2 = Txn(2, 1, null, setOf("y"), setOf("x"))
        val t3 = Txn(3, 1, 2, setOf(), setOf("y"))
        assertEquals(listOf(2), pivots(listOf(t1, t2, t3)))
    }
}
