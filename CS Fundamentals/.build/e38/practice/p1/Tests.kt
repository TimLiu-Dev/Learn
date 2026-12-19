import org.junit.Assert.*
import org.junit.Test

class CacheTest {
    private fun Cache.run(vararg addresses: Long) = addresses.joinToString("") { if (access(it)) "H" else "M" }

    @Test fun `bytes in the same block hit after the first miss`() {
        val c = Cache(1024, 64, 1)
        assertEquals("MHHM", c.run(0, 8, 63, 64))
        assertEquals(2, c.hits); assertEquals(2, c.misses)
    }

    @Test fun `direct-mapped blocks one cache size apart evict each other`() {
        val c = Cache(1024, 64, 1)
        assertEquals("0 and 1024 share set 0", "MMMM", c.run(0, 1024, 0, 1024))
    }

    @Test fun `two ways hold both conflicting blocks`() {
        val c = Cache(1024, 64, 2)
        assertEquals("MMHH", c.run(0, 512, 0, 512))       // 8 sets: 0 and 512 share set 0
    }

    @Test fun `the least recently used block is evicted, not the oldest`() {
        val c = Cache(1024, 64, 2)
        assertEquals("touch 0, 512, 0, then 1024 evicts 512", "MMHMH", c.run(0, 512, 0, 1024, 0))
        assertEquals("512 was evicted", "M", c.run(512))
    }

    @Test fun `the address splits into set and tag`() {
        val c = Cache(8192, 64, 1)
        c.access(0x12345)
        assertEquals("set 13 holds tag 9", listOf(9L), c.lines[13].toList())
    }
}
