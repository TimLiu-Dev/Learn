package dev.fieldnotes

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dev.fieldnotes.local.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class M2StorageTest {
    private val database = memoryDatabase()
    private val dao = database.notes()
    private var requests = 0
    private val repository = RoomNotesRepository(dao) { requests++ }
    @AfterTest fun close() = database.close()

    @Test fun created_notes_show_at_once_and_wait_for_upload() = runBlocking {
        val id = repository.create("Pump", "Check seal")
        val note = repository.observeNotes().first().single()
        assertEquals(id, note.id); assertTrue(note.isPending); assertEquals(1, requests)
        assertEquals(note, repository.find(id))
    }

    @Test fun edits_are_marked_for_upload() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "", false, version = 5, dirty = false))
        repository.edit("1", "Pump 7", null); repository.setDone("1", true)
        val row = assertNotNull(dao.get("1"))
        assertEquals(NoteEntity("1", "Pump 7", "", true, version = 5, dirty = true), row)
        assertEquals(2, requests)
    }

    @Test fun saving_the_same_text_does_nothing() = runBlocking {
        val row = NoteEntity("1", "Pump", "", false, version = 5, dirty = false)
        dao.put(row); repository.edit("1", "Pump", "")
        assertEquals(row, dao.get("1")); assertEquals(0, requests)
    }

    @Test fun deleting_hides_the_note_but_remembers_to_tell_the_server() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "", false, version = 5, dirty = false))
        repository.delete("1")
        assertEquals(emptyList(), repository.observeNotes().first()); assertNull(repository.find("1"))
        assertEquals(listOf(true to true), dao.dirty().map { it.deleted to it.dirty }); assertEquals(1, requests)
    }

    @Test fun deleting_a_new_note_also_waits_for_the_server() = runBlocking {
        val id = repository.create("Oops", "")
        repository.delete(id) // its upload may be on the way right now
        assertEquals(emptyList(), repository.observeNotes().first()); assertEquals(true, dao.get(id)?.deleted)
    }

    @Test fun dismissing_lost_text_needs_no_upload() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "", false, version = 5, dirty = false, lostText = "mine"))
        repository.dismissLostText("1")
        assertNull(dao.get("1")?.lostText); assertEquals(false, dao.get("1")?.dirty); assertEquals(0, requests)
    }

    @Test fun version_1_notes_survive_the_migration() = runBlocking {
        val file = File.createTempFile("notes", ".db").apply { delete() }
        val old = BundledSQLiteDriver().open(file.path)
        old.execSQL("CREATE TABLE notes (id TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, done INTEGER NOT NULL, version INTEGER NOT NULL, baseJson TEXT, dirty INTEGER NOT NULL, deleted INTEGER NOT NULL, sentJson TEXT, PRIMARY KEY(id))")
        old.execSQL("CREATE TABLE sync_state (id INTEGER NOT NULL, cursor TEXT, PRIMARY KEY(id))")
        old.execSQL("INSERT INTO notes VALUES ('1','Old note','text',1,4,NULL,0,0,NULL)")
        old.execSQL("PRAGMA user_version = 1")
        old.close()
        val upgraded = Room.databaseBuilder<AppDatabase>(file.path).buildAppDatabase(Dispatchers.IO)
        try {
            assertEquals(NoteEntity("1", "Old note", "text", true, 4, null, false, false, null, null), upgraded.notes().get("1"))
        } finally { upgraded.close(); file.delete() }
        Unit
    }
}
