package dev.fieldnotes.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import dev.fieldnotes.model.Note
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.model.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * MILESTONE 2 - storage (lessons 20 to 22)
 *
 * The migration: version 2 added the nullable TEXT column lostText to notes.
 * Existing notes must survive.
 *
 * The repository: the screen reads only from Room, and every change is written to Room first.
 *  - A change sets dirty = true, then calls scheduler.requestSync().
 *  - Saving identical text changes nothing and schedules nothing.
 *  - edit(): null means the user did not touch that field. Leave it as it is.
 *  - delete(): mark the note deleted and dirty, so the server can be told. Do this for new notes
 *    too: version 0 only means "no answer yet", and an upload may be on its way right now.
 *  - Use dao.update(id) { } so read-change-write is one transaction.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M2*"
 */
val Migration1To2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {}
}

class RoomNotesRepository(private val dao: NoteDao, private val scheduler: SyncScheduler) : NotesRepository {
    override fun observeNotes(): Flow<List<Note>> = flowOf(emptyList())
    override suspend fun find(id: String): Note? = null
    override suspend fun create(title: String, body: String): String = ""
    override suspend fun edit(id: String, title: String?, body: String?) {}
    override suspend fun setDone(id: String, done: Boolean) {}
    override suspend fun delete(id: String) {}
    override suspend fun dismissLostText(id: String) {}
}
