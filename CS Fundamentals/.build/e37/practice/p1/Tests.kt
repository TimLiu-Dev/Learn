import org.junit.Assert.*
import org.junit.Test

class ListHeapTest {
    private fun ListHeap.map() = blocks.joinToString("") { "[${if (it.free) "F" else "A"} ${it.size}]" }

    @Test fun `malloc rounds up to 16 and splits off the rest`() {
        val h = ListHeap(128)
        assertEquals(0, h.malloc(10))
        assertEquals(16, h.malloc(16))
        assertEquals("[A 16][A 16][F 96]", h.map())
    }

    @Test fun `an exact fit takes the whole block, with nothing to split`() {
        val h = ListHeap(64)
        assertEquals(0, h.malloc(64))
        assertEquals("[A 64]", h.map())
        assertEquals("no room left", -1, h.malloc(1))
    }

    @Test fun `free merges with free blocks on both sides`() {
        val h = ListHeap(96)
        val a = h.malloc(32); val b = h.malloc(32); val c = h.malloc(32)
        h.free(a); h.free(c)
        assertEquals("[F 32][A 32][F 32]", h.map())
        h.free(b)
        assertEquals("freeing the middle joins all three", "[F 96]", h.map())
    }

    @Test fun `free merges with a free left neighbour`() {
        val h = ListHeap(128)
        val a = h.malloc(32); val b = h.malloc(32); h.malloc(32)
        h.free(a); h.free(b)
        assertEquals("[F 64][A 32][F 32]", h.map())
    }

    @Test fun `first fit and best fit choose different holes`() {
        fun holes(bestFit: Boolean): ListHeap {
            val h = ListHeap(256, bestFit)
            val a = h.malloc(64); h.malloc(16); val b = h.malloc(32); h.malloc(16)
            h.free(a); h.free(b)                       // holes: 64 at 0, 32 at 80, 128 at 128
            return h
        }
        assertEquals("first fit takes the first hole", 0, holes(false).malloc(20))
        assertEquals("best fit takes the 32-byte hole", 80, holes(true).malloc(20))
    }

    @Test fun `enough free bytes in total is not enough`() {
        val h = ListHeap(96)
        val a = h.malloc(32); h.malloc(32); val c = h.malloc(32)
        h.free(a); h.free(c)
        assertEquals("64 bytes are free, but in two 32-byte holes", -1, h.malloc(48))
    }
}
