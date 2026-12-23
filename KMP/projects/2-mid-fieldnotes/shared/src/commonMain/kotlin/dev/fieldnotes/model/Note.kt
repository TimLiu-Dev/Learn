package dev.fieldnotes.model

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** What the UI shows. */
data class Note(
    val id: String,
    val title: String,
    val body: String,
    val done: Boolean,
    val isPending: Boolean,
    /** Text of yours that lost a merge. Shown so nothing disappears silently. */
    val lostText: String?,
)

/** The part of a note a user can edit, and the part a merge compares. */
@Serializable
data class NoteFields(val title: String, val body: String, val done: Boolean)

interface NotesRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun find(id: String): Note?
    suspend fun create(title: String, body: String): String
    /** null means: leave this field as it is. */
    suspend fun edit(id: String, title: String?, body: String?)
    suspend fun setDone(id: String, done: Boolean)
    suspend fun delete(id: String)
    suspend fun dismissLostText(id: String)
}

/** Runs after local changes so the platform can schedule an upload. */
fun interface SyncScheduler { fun requestSync() }

sealed interface SyncOutcome {
    /** Everything was exchanged. rejected = notes the server refused and that need a look. */
    data class Done(val rejected: Int = 0) : SyncOutcome
    data object TryLater : SyncOutcome
    data object SignedOut : SyncOutcome
}
