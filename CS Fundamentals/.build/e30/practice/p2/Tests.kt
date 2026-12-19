import org.junit.Assert.*
import org.junit.Test

class HeapTest {
    private fun message(block: () -> Unit): String =
        try { block(); "nothing thrown" } catch (e: HeapError) { e.message ?: "" }

    @Test fun `blocks are handed out side by side after the NULL page`() {
        val h = Heap(64)
        val p = h.malloc(4)
        val q = h.malloc(10)
        assertEquals("the first block starts at 8", 8, p)
        assertEquals("the second starts right after the first", 12, q)
        h.store(q, 9, 42)
        assertEquals(42.toByte(), h.load(q, 9))
    }

    @Test fun `writing one past the end is caught`() {
        val h = Heap(64)
        val p = h.malloc(4)
        h.store(p, 3, 1)
        assertEquals("a[4] in a 4-byte block", "heap-buffer-overflow", message { h.store(p, 4, 1) })
        assertEquals("heap-buffer-overflow", message { h.load(p, -1) })
    }

    @Test fun `using a freed block is caught`() {
        val h = Heap(64)
        val p = h.malloc(8)
        h.free(p)
        assertEquals("use after free", message { h.load(p, 0) })
        assertEquals("use after free", message { h.store(p, 0, 1) })
    }

    @Test fun `bad frees are caught and free of NULL is fine`() {
        val h = Heap(64)
        val p = h.malloc(8)
        h.free(0)
        assertEquals("an address inside a block isn't a block start", "invalid free", message { h.free(p + 1) })
        h.free(p)
        assertEquals("double free", message { h.free(p) })
    }

    @Test fun `a freed block is reused, so a stale pointer looks valid again`() {
        val h = Heap(64)
        val p = h.malloc(8)
        val other = h.malloc(4)
        h.free(p)
        val q = h.malloc(6)
        assertEquals("first fit reuses the freed block", p, q)
        assertNotEquals(other, q)
        h.store(q, 0, 7)
        assertEquals("the old pointer p now reads q's data, and no check can tell", 7.toByte(), h.load(p, 0))
    }

    @Test fun `malloc returns NULL when the heap is full`() {
        val h = Heap(16)
        assertEquals(8, h.malloc(8))
        assertEquals("no room for one more byte", 0, h.malloc(1))
    }
}
