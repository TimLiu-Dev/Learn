package dev.fieldnotes.remote

import dev.fieldnotes.model.NoteFields
import kotlinx.serialization.Serializable

@Serializable
data class NoteDto(val id: String, val version: Long, val fields: NoteFields, val deleted: Boolean = false)

@Serializable
data class ChangesPage(val notes: List<NoteDto>, val cursor: String, val hasMore: Boolean = false)

/** baseVersion is the server version this change started from. 0 means the note is new. */
@Serializable
data class NoteChange(val id: String, val baseVersion: Long, val fields: NoteFields, val deleted: Boolean = false)

sealed interface PushResult {
    data class Accepted(val note: NoteDto) : PushResult
    /** Somebody else changed the note first. This is their version. */
    data class Conflict(val current: NoteDto) : PushResult
}

sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    /** No connection, a timeout or a 5xx: the same request may work later. */
    data object Unavailable : ApiResult<Nothing>
    data object SignedOut : ApiResult<Nothing>
    /** 4xx: sending it again will not help. */
    data class Rejected(val status: Int) : ApiResult<Nothing>
}

interface NotesRemote {
    suspend fun changes(since: String?): ApiResult<ChangesPage>
    suspend fun push(change: NoteChange): ApiResult<PushResult>
}

@Serializable
data class Tokens(val access: String, val refresh: String)

interface TokenStore {
    suspend fun read(): Tokens?
    suspend fun write(tokens: Tokens?)
}
