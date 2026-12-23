package drills

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Lesson08Test {
    @Test fun shows_progress_then_message() = runTest {
        val holder = SaveStateHolder(backgroundScope) { delay(100) }
        holder.onSaveClicked()
        runCurrent()
        assertEquals(SaveState(isSaving = true), holder.state.value)
        advanceTimeBy(101)
        assertEquals(SaveState(isSaving = false, message = "Saved"), holder.state.value)
    }

    @Test fun double_click_saves_once() = runTest {
        var saves = 0
        val holder = SaveStateHolder(backgroundScope) { saves++; delay(100) }
        holder.onSaveClicked()
        holder.onSaveClicked()
        advanceTimeBy(300)
        assertEquals(1, saves)
    }

    @Test fun failure_becomes_a_message_and_allows_retry() = runTest {
        var attempts = 0
        val holder = SaveStateHolder(backgroundScope) { if (++attempts == 1) error("disk full") }
        holder.onSaveClicked(); runCurrent()
        assertEquals("Could not save", holder.state.value.message)
        holder.onSaveClicked(); runCurrent()
        assertEquals("Saved", holder.state.value.message)
    }

    @Test fun message_survives_until_shown() = runTest {
        val holder = SaveStateHolder(backgroundScope) { }
        holder.onSaveClicked(); runCurrent()
        assertEquals("Saved", holder.state.value.message)
        holder.onMessageShown()
        assertNull(holder.state.value.message)
    }
}
