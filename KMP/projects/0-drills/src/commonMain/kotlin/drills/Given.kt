package drills

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

// Types the drills share. Read them, but you never need to edit this file.

// ---- Lesson 06
interface PowerReader { val percent: Int; val isCharging: Boolean }
interface NetworkReader { val isOnline: Boolean; val isMetered: Boolean }
enum class SyncDecision { RUN_NOW, WAIT_FOR_NETWORK, WAIT_FOR_POWER }

// ---- Lesson 07
data class Dashboard(val profile: String, val alerts: List<String>, val alertsFailed: Boolean)

// ---- Lesson 08
data class SaveState(val isSaving: Boolean = false, val message: String? = null)

// ---- Lesson 12
sealed interface Route {
    data object Home : Route
    data class Note(val id: String) : Route
    data class EditNote(val id: String) : Route
}

// ---- Lesson 16
@Serializable data class NoteDto(val id: String, val title: String)
@Serializable data class NotePage(val items: List<NoteDto>, val nextCursor: String? = null)

// ---- Lesson 18
data class Tokens(val access: String, val refresh: String)
interface TokenStore {
    suspend fun read(): Tokens?
    suspend fun write(tokens: Tokens?)
}
sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    data object Offline : ApiResult<Nothing>
    data object SignedOut : ApiResult<Nothing>
    data class Rejected(val status: Int) : ApiResult<Nothing>
    data class ServerDown(val status: Int) : ApiResult<Nothing>
}

// ---- Lesson 19
data class LiveEvent(val id: Long, val text: String)

// ---- Lesson 22
data class NoteFields(val title: String, val body: String, val done: Boolean)
data class Merge(val result: NoteFields, val conflicts: Set<String>)

// ---- Lesson 27
interface NoteStore {
    fun observe(): Flow<List<NoteDto>>
    suspend fun put(note: NoteDto)
    suspend fun remove(id: String)
}

// ---- Lesson 38
interface Subscription { fun cancel() }

// ---- Lesson 39
data class Mismatch(val operation: String, val legacy: String, val shared: String)
