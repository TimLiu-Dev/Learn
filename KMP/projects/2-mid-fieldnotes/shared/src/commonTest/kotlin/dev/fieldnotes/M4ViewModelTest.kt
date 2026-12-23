package dev.fieldnotes

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import dev.fieldnotes.model.*
import dev.fieldnotes.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlin.test.*

private class FakeNotes(vararg initial: Note) : NotesRepository {
    val notes = MutableStateFlow(initial.toList())
    val log = mutableListOf<String>()
    private fun update(id: String, change: (Note) -> Note) = notes.update { l -> l.map { if (it.id == id) change(it) else it } }
    override fun observeNotes() = notes
    override suspend fun find(id: String): Note? { delay(10); return notes.value.find { it.id == id } }
    override suspend fun create(title: String, body: String): String {
        delay(50); log += "create $title|$body"; notes.update { it + note("new", title, body) }; return "new"
    }
    override suspend fun edit(id: String, title: String?, body: String?) { log += "edit $id $title|$body"; update(id) { it.copy(title = title ?: it.title, body = body ?: it.body) } }
    override suspend fun setDone(id: String, done: Boolean) = update(id) { it.copy(done = done) }
    override suspend fun delete(id: String) { delay(10); log += "delete $id" }
    override suspend fun dismissLostText(id: String) { log += "dismiss $id" }
}
private fun note(id: String, title: String, body: String = "", lost: String? = null) = Note(id, title, body, false, false, lost)

@OptIn(ExperimentalCoroutinesApi::class)
class M4ViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test fun syncs_on_open_and_shows_progress() = runTest {
        var syncs = 0
        val viewModel = NotesViewModel(FakeNotes(note("1", "Pump"))) { syncs++; delay(100); SyncOutcome.Done() }
        viewModel.state.test {
            // The first item may still be the empty initial state.
            val busy = awaitItem().let { if (it.isSyncing) it else awaitItem() }
            assertTrue(busy.isSyncing); assertEquals("Pump", busy.notes.single().title)
            viewModel.onRefresh() // ignored while running
            val idle = awaitItem()
            assertFalse(idle.isSyncing); assertNull(idle.banner); assertEquals(1, syncs)
        }
    }

    @Test fun every_outcome_has_its_banner() = runTest {
        val outcomes = listOf(
            SyncOutcome.TryLater to Banner.OFFLINE, SyncOutcome.SignedOut to Banner.SIGNED_OUT,
            SyncOutcome.Done(rejected = 2) to Banner.REJECTED, SyncOutcome.Done() to null,
        )
        for ((outcome, banner) in outcomes) {
            val viewModel = NotesViewModel(FakeNotes()) { outcome }
            backgroundScope.launch { viewModel.state.collect() }
            advanceUntilIdle()
            assertEquals(NotesState(banner = banner), viewModel.state.value)
        }
    }

    @Test fun search_ignores_case_and_looks_in_the_body() = runTest {
        val viewModel = NotesViewModel(FakeNotes(note("1", "Pump"), note("2", "Door", "near PUMP room"), note("3", "Roof"))) { SyncOutcome.Done() }
        backgroundScope.launch { viewModel.state.collect() }
        viewModel.onSearch("pump"); advanceUntilIdle()
        assertEquals(listOf("1", "2"), viewModel.state.value.notes.map { it.id })
        viewModel.onSearch(""); advanceUntilIdle(); assertEquals(3, viewModel.state.value.notes.size)
        viewModel.onToggle("3", true); advanceUntilIdle(); assertTrue(viewModel.state.value.notes.last().done)
    }

    @Test fun editor_loads_and_saves_after_a_pause() = runTest {
        val notes = FakeNotes(note("1", "Pump", "Seal", lost = "mine"))
        val editor = EditorViewModel("1", notes, this); advanceUntilIdle()
        assertEquals(EditorState("Pump", "Seal", "mine"), editor.state.value)
        editor.onTitle("Pump 7"); advanceTimeBy(400); editor.onTitle("Pump 77"); advanceTimeBy(400)
        assertEquals(emptyList(), notes.log)
        advanceTimeBy(200); assertEquals(listOf("edit 1 Pump 77|null"), notes.log)
        editor.onDismissLostText(); advanceUntilIdle()
        assertNull(editor.state.value.lostText); assertEquals("dismiss 1", notes.log.last())
    }

    @Test fun a_new_note_is_created_once() = runTest {
        val notes = FakeNotes(); val editor = EditorViewModel(null, notes, this)
        advanceUntilIdle(); editor.onTitle("  "); advanceUntilIdle(); assertEquals(emptyList(), notes.log)
        editor.onTitle("Pump"); advanceTimeBy(520) // the slow create is now running
        editor.onBody("Seal"); advanceUntilIdle()
        assertEquals(listOf("create Pump|", "edit new null|Seal"), notes.log)
    }

    @Test fun typing_before_the_note_has_loaded_keeps_the_other_field() = runTest {
        val notes = FakeNotes(note("1", "Pump", "Seal")); val editor = EditorViewModel("1", notes, this)
        editor.onTitle("Pump 7"); advanceUntilIdle()
        assertEquals(EditorState("Pump 7", "Seal"), editor.state.value); assertEquals(listOf("edit 1 Pump 7|null"), notes.log)
    }

    @Test fun text_from_another_device_appears_and_is_not_overwritten() = runTest {
        val notes = FakeNotes(note("1", "Pump", "Seal")); val editor = EditorViewModel("1", notes, this); advanceUntilIdle()
        notes.notes.value = listOf(note("1", "Pump", "Theirs", lost = "Seal 2")); advanceUntilIdle()
        assertEquals(EditorState("Pump", "Theirs", "Seal 2"), editor.state.value)
        editor.onTitle("Pump 7"); advanceUntilIdle()
        assertEquals("Theirs", notes.notes.value.single().body)
    }

    @Test fun unsaved_typing_is_not_replaced() = runTest {
        val notes = FakeNotes(note("1", "Pump", "Seal")); val editor = EditorViewModel("1", notes, this); advanceUntilIdle()
        editor.onTitle("Pump 7"); notes.notes.value = listOf(note("1", "Theirs", "Their body")); advanceTimeBy(100)
        assertEquals(EditorState("Pump 7", "Their body"), editor.state.value)
    }

    @Test fun leaving_quickly_still_saves() = runTest {
        val notes = FakeNotes(); val editor = EditorViewModel(null, notes, this)
        val store = ViewModelStore().apply { put("editor", editor) }
        editor.onTitle("Pump"); store.clear(); advanceUntilIdle()
        assertEquals(listOf("create Pump|"), notes.log)
    }

    @Test fun deleting_wins_over_a_waiting_save() = runTest {
        val notes = FakeNotes(note("1", "Pump")); val editor = EditorViewModel("1", notes, this)
        val store = ViewModelStore().apply { put("editor", editor) }
        advanceUntilIdle(); editor.onTitle("Changed"); editor.onDelete(); store.clear(); advanceUntilIdle()
        assertEquals(listOf("delete 1"), notes.log)
    }
}
