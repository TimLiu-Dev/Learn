package drills

import kotlin.test.*

class Lesson40Test {
    private val cache = ByteBudgetCache(10)

    @Test fun stores_and_reads() {
        cache.put("a", ByteArray(4))
        assertEquals(4, cache.get("a")?.size); assertNull(cache.get("b")); assertEquals(4, cache.sizeInBytes)
    }
    @Test fun evicts_least_recently_used() {
        cache.put("a", ByteArray(4)); cache.put("b", ByteArray(4))
        cache.get("a")
        cache.put("c", ByteArray(4))
        assertNull(cache.get("b"), "b was used longest ago")
        assertNotNull(cache.get("a")); assertNotNull(cache.get("c")); assertEquals(8, cache.sizeInBytes)
    }
    @Test fun replacing_does_not_double_count() {
        cache.put("a", ByteArray(6)); cache.put("a", ByteArray(5)); cache.put("b", ByteArray(5))
        assertEquals(10, cache.sizeInBytes); assertNotNull(cache.get("a"))
    }
    @Test fun oversized_value_is_refused_and_clears_the_stale_one() {
        cache.put("b", ByteArray(3)); cache.put("a", ByteArray(3)); cache.put("a", ByteArray(11))
        assertNull(cache.get("a")); assertNotNull(cache.get("b")); assertEquals(3, cache.sizeInBytes)
    }
    @Test fun can_evict_several_at_once() {
        repeat(5) { cache.put("k$it", ByteArray(2)) }
        cache.put("big", ByteArray(9))
        assertEquals(9, cache.sizeInBytes); assertNull(cache.get("k4"))
    }
}
