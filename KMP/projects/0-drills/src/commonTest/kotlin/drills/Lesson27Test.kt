package drills

import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class Lesson27Test {
    private val a = NoteDto("1", "Alpha")
    private val b = NoteDto("2", "Beta")

    @Test fun starts_with_the_initial_list_sorted() = runTest {
        assertEquals(listOf(a, b), FakeNoteStore(listOf(b, a)).observe().first())
    }

    @Test fun emits_after_every_change() = runTest {
        val store = FakeNoteStore()
        store.observe().test {
            assertEquals(emptyList(), awaitItem())
            store.put(b); assertEquals(listOf(b), awaitItem())
            store.put(a); assertEquals(listOf(a, b), awaitItem())
            store.put(a.copy(title = "Zeta")); assertEquals(listOf("Beta", "Zeta"), awaitItem().map { it.title })
            store.remove("2"); assertEquals(listOf("Zeta"), awaitItem().map { it.title })
        }
    }

    @Test fun fails_once_on_request_and_keeps_the_data() = runTest {
        val store = FakeNoteStore(listOf(a))
        store.failNextWrite = true
        assertFailsWith<IllegalStateException> { store.remove("1") }
        assertEquals(listOf(a), store.observe().first())
        store.remove("1")
        assertEquals(emptyList(), store.observe().first())
    }
}
