package dev.fieldnotes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fieldnotes.model.Note
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.model.SyncOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Banner { OFFLINE, SIGNED_OUT, REJECTED }

data class NotesState(
    val notes: List<Note> = emptyList(),
    val query: String = "",
    val isSyncing: Boolean = false,
    val banner: Banner? = null,
)

data class EditorState(val title: String = "", val body: String = "", val lostText: String? = null)

class NotesViewModel(
    private val repository: NotesRepository,
    private val sync: suspend () -> SyncOutcome,
) : ViewModel() {
    private data class Extra(val query: String = "", val isSyncing: Boolean = false, val banner: Banner? = null)
    private val extra = MutableStateFlow(Extra())

    val state: StateFlow<NotesState> = combine(repository.observeNotes(), extra) { notes, extra ->
        val visible = notes.filter { it.matches(extra.query) }
        NotesState(visible, extra.query, extra.isSyncing, extra.banner)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesState())

    init { onRefresh() }

    fun onSearch(query: String) = extra.update { it.copy(query = query) }

    fun onRefresh() {
        if (extra.value.isSyncing) return
        extra.update { it.copy(isSyncing = true) }
        viewModelScope.launch {
            val banner = when (val outcome = sync()) {
                is SyncOutcome.Done -> if (outcome.rejected > 0) Banner.REJECTED else null
                SyncOutcome.TryLater -> Banner.OFFLINE
                SyncOutcome.SignedOut -> Banner.SIGNED_OUT
            }
            extra.update { it.copy(isSyncing = false, banner = banner) }
        }
    }

    fun onToggle(id: String, done: Boolean) { viewModelScope.launch { repository.setDone(id, done) } }

    private fun Note.matches(query: String) =
        title.contains(query.trim(), ignoreCase = true) || body.contains(query.trim(), ignoreCase = true)
}

class EditorViewModel(
    id: String?,
    private val repository: NotesRepository,
    /** Lives as long as the app. Work started here survives this screen. */
    private val appScope: CoroutineScope,
) : ViewModel() {
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private var noteId = id
    private var saved = EditorState()
    private var saveJob: Job? = null
    private var isDeleted = false
    private val saving = Mutex()

    init {
        viewModelScope.launch {
            // Any emission only says that something changed. Read the note under the lock,
            // so an older value can never replace text we have just saved.
            repository.observeNotes().collect { saving.withLock { refresh() } }
        }
    }

    private suspend fun refresh() {
        val id = noteId
        if (id == null || isDeleted) return
        val note = repository.find(id)
        if (note == null) { noteId = null; return } // deleted elsewhere: typing again makes a new note
        val before = saved
        saved = EditorState(note.title, note.body, note.lostText)
        // Take over new text from other devices, but never touch a field with unsaved typing.
        _state.update {
            EditorState(
                title = if (it.title == before.title) note.title else it.title,
                body = if (it.body == before.body) note.body else it.body,
                lostText = note.lostText,
            )
        }
    }

    fun onTitle(title: String) = type { it.copy(title = title) }
    fun onBody(body: String) = type { it.copy(body = body) }

    private fun type(change: (EditorState) -> EditorState) {
        _state.update(change)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            save()
        }
    }

    // NonCancellable: once a save has started it finishes, so a note is never created twice.
    private suspend fun save() = withContext(NonCancellable) {
        saving.withLock {
            val now = _state.value
            // Send only what the user changed. The other field may have a newer value by now.
            val title = now.title.takeIf { it != saved.title }
            val body = now.body.takeIf { it != saved.body }
            if (isDeleted || (title == null && body == null)) return@withLock
            val id = noteId
            when {
                id != null -> repository.edit(id, title, body)
                now.title.isNotBlank() || now.body.isNotBlank() -> noteId = repository.create(now.title, now.body)
            }
            saved = now
        }
    }

    fun onDismissLostText() {
        _state.update { it.copy(lostText = null) }
        viewModelScope.launch { noteId?.let { repository.dismissLostText(it) } }
    }

    fun onDelete() {
        isDeleted = true
        saveJob?.cancel()
        // The screen closes right after this call, so the delete must outlive this ViewModel.
        appScope.launch {
            saving.withLock { noteId?.let { repository.delete(it) } }
        }
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here, so it cannot run anything.
        appScope.launch { save() }
    }
}
