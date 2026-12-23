package dev.fieldnotes.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import dev.fieldnotes.model.Note
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.model.SyncScheduler
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Migration1To2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE notes ADD COLUMN lostText TEXT")
    }
}

class RoomNotesRepository(private val dao: NoteDao, private val scheduler: SyncScheduler) : NotesRepository {
    override fun observeNotes(): Flow<List<Note>> = dao.observeVisible().map { rows -> rows.map { it.toNote() } }

    override suspend fun find(id: String): Note? = dao.get(id)?.takeUnless { it.deleted }?.toNote()

    override suspend fun create(title: String, body: String): String {
        val id = Uuid.random().toString() // made here, so creating a note works offline
        dao.put(NoteEntity(id, title, body, done = false))
        scheduler.requestSync()
        return id
    }

    override suspend fun edit(id: String, title: String?, body: String?) =
        change(id) { it.copy(title = title ?: it.title, body = body ?: it.body) }

    override suspend fun setDone(id: String, done: Boolean) = change(id) { it.copy(done = done) }

    override suspend fun delete(id: String) = change(id) { it.copy(deleted = true) }

    // Only this phone cares about lostText, so nothing needs uploading.
    override suspend fun dismissLostText(id: String) = dao.update(id) { it?.copy(lostText = null) }

    private suspend fun change(id: String, transform: (NoteEntity) -> NoteEntity) {
        var changed = false
        dao.update(id) { before ->
            val after = before?.let(transform)
            changed = after != before
            if (changed) after?.copy(dirty = true) else after
        }
        if (changed) scheduler.requestSync()
    }

    private fun NoteEntity.toNote() = Note(id, title, body, done, isPending = dirty, lostText = lostText)
}
