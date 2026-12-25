package ondevice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class StreamingTest {
    @Test fun `joins tokens inside one window`() = runTest {
        val tokens = flow { for (t in listOf("He", "llo", "!")) { emit(t); delay(10) } }
        assertEquals(listOf("Hello!"), tokens.coalesce(40).toList())
    }

    @Test fun `a stalled model does not hide text`() = runTest {
        val shownAt = mutableListOf<Pair<Long, String>>()
        val tokens = flow { emit("Hi"); delay(5_000); emit(" there") }
        tokens.coalesce(40).collect { shownAt += currentTime to it }
        assertEquals(listOf(40L to "Hi", 5_040L to " there"), shownAt)
    }

    @Test fun `loses nothing in a long stream`() = runTest {
        val all = (1..500).map { "$it," }
        val tokens = flow { for (t in all) { emit(t); delay(7) } }
        val chunks = tokens.coalesce(40).toList()
        assertEquals(all.joinToString(""), chunks.joinToString(""))
        assert(chunks.size < 120) { "expected far fewer UI updates than tokens, got ${chunks.size}" }
    }

    @Test fun `empty stream gives nothing`() = runTest {
        assertEquals(emptyList(), emptyFlow<String>().coalesce(40).toList())
    }
}
