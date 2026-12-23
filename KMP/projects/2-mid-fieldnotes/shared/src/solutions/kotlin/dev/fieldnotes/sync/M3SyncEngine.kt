package dev.fieldnotes.sync

import dev.fieldnotes.local.NoteDao
import dev.fieldnotes.local.NoteEntity
import dev.fieldnotes.local.SyncStateEntity
import dev.fieldnotes.model.NoteFields
import dev.fieldnotes.model.SyncOutcome
import dev.fieldnotes.model.merge
import dev.fieldnotes.remote.ApiResult
import dev.fieldnotes.remote.NoteChange
import dev.fieldnotes.remote.NoteDto
import dev.fieldnotes.remote.NotesRemote
import dev.fieldnotes.remote.PushResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class SyncEngine(private val dao: NoteDao, private val remote: NotesRemote) {
    private val mutex = Mutex()

    suspend fun sync(): SyncOutcome = mutex.withLock {
        var rejected = 0
        for (note in dao.dirty()) {
            when (val result = push(note.id)) {
                is SyncOutcome.Done -> rejected += result.rejected
                else -> return result
            }
        }
        when (val result = pull()) {
            is SyncOutcome.Done -> SyncOutcome.Done(rejected)
            else -> result
        }
    }

    private suspend fun push(id: String): SyncOutcome {
        repeat(MAX_ATTEMPTS) {
            // Read again on every try: a merge, or the user, may have changed the note.
            val change = nextChange(id) ?: return SyncOutcome.Done()
            when (val result = remote.push(change)) {
                is ApiResult.Ok -> when (val answer = result.value) {
                    is PushResult.Accepted -> accept(change, answer.note)
                    is PushResult.Conflict -> {
                        val server = answer.current
                        // Is it our own change? Then an earlier try did arrive, and only the answer was lost.
                        val isOurs = server.fields == change.fields && server.deleted == change.deleted
                        if (isOurs) accept(change, server) else rebase(change, server)
                    }
                }
                is ApiResult.Rejected -> {
                    dao.update(id) { it?.copy(sentJson = null) } // answered, so the next try may send newer text
                    return SyncOutcome.Done(rejected = 1)
                }
                ApiResult.SignedOut -> return SyncOutcome.SignedOut
                ApiResult.Unavailable -> return SyncOutcome.TryLater
            }
        }
        return if (dao.get(id)?.dirty == true) SyncOutcome.TryLater else SyncOutcome.Done()
    }

    /** What to send now, or null if there is nothing. Stored first, so that even a crash cannot make us forget it. */
    private suspend fun nextChange(id: String): NoteChange? {
        var change: NoteChange? = null
        dao.update(id) { row ->
            if (row == null || !row.dirty) return@update row
            val next = row.sentJson?.let { Json.decodeFromString<NoteChange>(it) }
                ?: NoteChange(id, row.version, row.fields(), row.deleted)
            change = next
            row.copy(sentJson = Json.encodeToString(next))
        }
        return change
    }

    private suspend fun accept(sent: NoteChange, saved: NoteDto) = dao.update(sent.id) { current ->
        when {
            current == null -> null
            // The user changed it during the upload. Stay dirty, so the newer text is sent too.
            current.fields() != sent.fields || current.deleted != sent.deleted -> current.basedOn(saved)
            saved.deleted -> null
            else -> current.with(saved.fields).basedOn(saved).copy(dirty = false)
        }
    }

    private suspend fun rebase(sent: NoteChange, server: NoteDto) = dao.update(server.id) { local ->
        when {
            local == null -> null
            server.deleted && local.deleted -> null
            // An edit beats a delete, on either side.
            server.deleted -> local.basedOn(server)
            local.deleted -> local.with(server.fields).basedOn(server).copy(deleted = false, dirty = false)
            else -> {
                // No base means a new note. The server can only know it from our first upload.
                val base = local.baseJson?.let { Json.decodeFromString<NoteFields>(it) } ?: sent.fields
                val merged = merge(base, local.fields(), server.fields)
                local.with(merged.result).basedOn(server).copy(
                    dirty = merged.result != server.fields,
                    // Two conflicts in a row must not erase the first lost text.
                    lostText = listOfNotNull(local.lostText, merged.lostText).joinToString("\n").ifBlank { null },
                )
            }
        }
    }

    private suspend fun pull(): SyncOutcome {
        while (true) {
            val page = when (val result = remote.changes(dao.cursor())) {
                is ApiResult.Ok -> result.value
                ApiResult.SignedOut -> return SyncOutcome.SignedOut
                is ApiResult.Rejected, ApiResult.Unavailable -> return SyncOutcome.TryLater
            }
            dao.inTransaction {
                page.notes.forEach { apply(it) }
                dao.putState(SyncStateEntity(cursor = page.cursor))
            }
            if (!page.hasMore) return SyncOutcome.Done()
        }
    }

    private suspend fun apply(incoming: NoteDto) = dao.update(incoming.id) { local ->
        when {
            local != null && (local.dirty || local.version >= incoming.version) -> local
            incoming.deleted -> null
            else -> (local ?: NoteEntity(incoming.id, "", "", false))
                .with(incoming.fields).basedOn(incoming).copy(dirty = false)
        }
    }

    private fun NoteEntity.fields() = NoteFields(title, body, done)
    private fun NoteEntity.with(fields: NoteFields) = copy(title = fields.title, body = fields.body, done = fields.done)
    private fun NoteEntity.basedOn(server: NoteDto) =
        copy(version = server.version, baseJson = Json.encodeToString(server.fields), sentJson = null)

    private companion object { const val MAX_ATTEMPTS = 3 }
}
