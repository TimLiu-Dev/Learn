package dev.fieldnotes.ui

import androidx.lifecycle.ViewModel
import dev.fieldnotes.model.Note
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.model.SyncOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Banner { OFFLINE, SIGNED_OUT, REJECTED }

data class NotesState(
    val notes: List<Note> = emptyList(),
    val query: String = "",
    val isSyncing: Boolean = false,
    val banner: Banner? = null,
)

data class EditorState(val title: String = "", val body: String = "", val lostText: String? = null)

/**
 * MILESTONE 4 - presentation (lessons 8 and 26)
 *
 * NotesViewModel
 *  - Sync once when created and on onRefresh(). Ignore a refresh while one is running.
 *  - Filter by title or body, ignoring case.
 *  - Banner: TryLater -> OFFLINE, SignedOut -> SIGNED_OUT, Done(rejected > 0) -> REJECTED, else none.
 *
 * EditorViewModel
 *  - id == null means a new note. Create it on the first save, then edit that same note.
 *  - Save 500 ms after the last keystroke, and never create an empty note.
 *  - Pass only the fields the user changed to edit(). Another device may have changed the other one.
 *  - Keep following the note. New text from another device replaces a field the user has not
 *    touched, and never one with unsaved typing.
 *  - Text typed just before leaving must not be lost: also save in onCleared().
 *    viewModelScope is already cancelled there. Use appScope, which lives as long as the app.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M4*"
 */
class NotesViewModel(
    private val repository: NotesRepository,
    private val sync: suspend () -> SyncOutcome,
) : ViewModel() {
    val state: StateFlow<NotesState> = MutableStateFlow(NotesState())
    fun onSearch(query: String) {}
    fun onRefresh() {}
    fun onToggle(id: String, done: Boolean) {}
}

class EditorViewModel(
    private val id: String?,
    private val repository: NotesRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {
    val state: StateFlow<EditorState> = MutableStateFlow(EditorState())
    fun onTitle(title: String) {}
    fun onBody(body: String) {}
    fun onDismissLostText() {}
    fun onDelete() {}
}
