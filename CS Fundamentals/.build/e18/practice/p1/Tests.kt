import org.junit.Assert.*
import org.junit.Test

class ArenaModelTest {
    @Test fun `alignUp rounds up to the next multiple and leaves aligned values alone`() {
        val a = ModelArena()
        assertEquals("alignUp(5, 8)", 8L, a.alignUp(5, 8))
        assertEquals("alignUp(16, 8)", 16L, a.alignUp(16, 8))
        assertEquals("alignUp(0, 4)", 0L, a.alignUp(0, 4))
        assertEquals("alignUp(17, 16)", 32L, a.alignUp(17, 16))
    }

    @Test fun `a long after one byte is padded to offset 8`() {
        val a = ModelArena()
        val b = a.allocate(1, 1)
        val l = a.allocate(8, 8)
        assertEquals(0L, b.offset)
        assertEquals("the long must start on an 8-byte boundary", 8L, l.offset)
        assertEquals("1 byte + 7 padding + 8", 16L, a.used)
    }

    @Test fun `an alignment that is not a power of two is refused`() {
        assertThrows(IllegalArgumentException::class.java) { ModelArena().allocate(4, 6) }
    }

    @Test fun `access must stay inside the slice`() {
        val a = ModelArena()
        val s = a.allocate(8, 4)
        a.checkAccess(s, 4, 4)                                  // the last int: fine
        assertThrows("4 bytes at offset 7 end at 11 > 8", IndexOutOfBoundsException::class.java) { a.checkAccess(s, 7, 4) }
        assertThrows(IndexOutOfBoundsException::class.java) { a.checkAccess(s, -1, 1) }
    }

    @Test fun `after close every access and allocation fails`() {
        val a = ModelArena()
        val s = a.allocate(8, 4)
        a.close()
        assertFalse(a.alive)
        val e = assertThrows(IllegalStateException::class.java) { a.checkAccess(s, 0, 4) }
        assertEquals("Already closed", e.message)
        assertThrows(IllegalStateException::class.java) { a.allocate(4, 4) }
    }

    @Test fun `closing twice is an error`() {
        val a = ModelArena()
        a.close()
        assertThrows(IllegalStateException::class.java) { a.close() }
    }
}
