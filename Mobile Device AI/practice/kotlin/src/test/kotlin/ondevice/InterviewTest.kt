package ondevice

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InterviewTest {
    @Test fun `searches only when the user stops typing`() = runTest {
        val searched = mutableListOf<String>()
        val typed = flow {
            for (text in listOf("n", "np", "npu")) { emit(text); delay(100) }
            delay(500); emit("  ")
            delay(500); emit("npu")
            delay(500)
        }
        assertEquals(listOf("result npu"), searchAsYouType(typed) { searched += it; "result $it" }.toList())
        assertEquals(listOf("npu"), searched)
    }

    @Test fun `a new text cancels the old search`() = runTest {
        val typed = flow { emit("slow"); delay(400); emit("fast"); delay(400) }
        val results = searchAsYouType(typed) { if (it == "slow") delay(10_000); it }.toList()
        assertEquals(listOf("fast"), results)
    }

    @Test fun `maps in parallel, in order, with a limit`() = runTest {
        var running = 0
        var most = 0
        val result = mapParallel((1..6).toList(), limit = 2) {
            most = maxOf(most, ++running)
            delay(100L * (7 - it))
            running--
            it * 10
        }
        assertEquals(listOf(10, 20, 30, 40, 50, 60), result)
        assertEquals(2, most)
        assertTrue(currentTime < 2_100, "one after the other would need 2100 ms")
    }

    @Test fun `one failure stops the others`() = runTest {
        assertFailsWith<IllegalStateException> {
            mapParallel(listOf(1, 2), limit = 2) { if (it == 2) error("broken") else awaitCancellation() }
        }
    }

    @Test fun `the cache drops the entry that was not used for the longest time`() {
        val cache = LruCache<String, Int>(capacity = 2)
        cache.put("a", 1)
        cache.put("b", 2)
        assertEquals(1, cache.get("a"))
        cache.put("c", 3)
        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
    }
}
