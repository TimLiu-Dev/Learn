package dev.fieldnotes

import dev.fieldnotes.local.NoteEntity
import dev.fieldnotes.model.NoteFields
import dev.fieldnotes.model.SyncOutcome
import dev.fieldnotes.remote.*
import dev.fieldnotes.sync.SyncEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.*

/** An in-memory server. It does not use your milestone 1 code, so you can do the milestones in any order. */
private class FakeRemote : NotesRemote {
    val notes = LinkedHashMap<String, NoteDto>()
    var clock = 0L
    var failure: ApiResult<Nothing>? = null
    var pageSize = 50
    var pushes = 0
    var active = 0
    var maxActive = 0
    var beforePush: suspend () -> Unit = {}
    var duringPush: suspend () -> Unit = {}
    var loseNextAnswer = false
    var breakNextPage = false

    fun store(id: String, fields: NoteFields, deleted: Boolean = false) =
        NoteDto(id, ++clock, fields, deleted).also { notes[id] = it }

    override suspend fun changes(since: String?): ApiResult<ChangesPage> {
        failure?.let { return it }
        val newer = notes.values.filter { it.version > (since?.toLong() ?: 0) }.sortedBy { it.version }
        var page = newer.take(pageSize)
        if (breakNextPage) {
            breakNextPage = false
            page = object : AbstractList<NoteDto>() { // the app dies halfway through this page
                override val size = newer.size
                override fun get(index: Int) = if (index == 0) newer[0] else error("crash")
            }
        }
        return ApiResult.Ok(ChangesPage(page, (newer.take(pageSize).lastOrNull()?.version ?: since?.toLong() ?: 0).toString(), newer.size > page.size))
    }

    override suspend fun push(change: NoteChange): ApiResult<PushResult> {
        failure?.let { return it }
        pushes++; active++; maxActive = maxOf(maxActive, active)
        try {
            delay(5); beforePush()
            if (change.fields.title == "bad") return ApiResult.Rejected(422)
            val current = notes[change.id]
            if ((current?.version ?: 0) != change.baseVersion) return ApiResult.Ok(PushResult.Conflict(current!!))
            val saved = store(change.id, change.fields, change.deleted)
            duringPush()
            if (loseNextAnswer) { loseNextAnswer = false; return ApiResult.Unavailable }
            return ApiResult.Ok(PushResult.Accepted(saved))
        } finally { active-- }
    }
}

class M3SyncTest {
    private val database = memoryDatabase()
    private val dao = database.notes()
    private val remote = FakeRemote()
    private val engine = SyncEngine(dao, remote)
    private val base = NoteFields("Pump", "Check seal", false)
    @AfterTest fun close() = database.close()

    /** A note both sides agree on, already pulled into the database. */
    private suspend fun synced(): NoteEntity {
        remote.store("1", base); engine.sync()
        return assertNotNull(dao.get("1"), "pull should have stored the note")
    }
    private suspend fun edit(change: (NoteEntity) -> NoteEntity) =
        dao.update("1") { change(it!!).copy(dirty = true) }
    private suspend fun fields(id: String = "1") = dao.get(id)?.let { NoteFields(it.title, it.body, it.done) }

    @Test fun uploads_new_notes() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "Check seal", false))
        assertEquals(SyncOutcome.Done(), engine.sync())
        assertEquals(base, remote.notes["1"]?.fields)
        val row = assertNotNull(dao.get("1")); assertFalse(row.dirty); assertEquals(1, row.version)
        engine.sync(); assertEquals(1, remote.pushes, "A clean note is not uploaded again")
    }

    @Test fun downloads_every_page() = runBlocking {
        remote.pageSize = 2
        repeat(5) { remote.store("$it", base) }
        assertEquals(SyncOutcome.Done(), engine.sync())
        assertEquals(5, (0..4).count { dao.get("$it")?.dirty == false }); assertEquals("5", dao.cursor())
    }

    @Test fun downloads_edits_and_deletes() = runBlocking {
        synced(); remote.store("2", base); engine.sync()
        remote.store("1", base.copy(done = true)); remote.store("2", base, deleted = true); engine.sync()
        assertEquals(base.copy(done = true), fields()); assertNull(dao.get("2"))
    }

    @Test fun merges_edits_to_different_fields() = runBlocking {
        synced(); edit { it.copy(title = "Pump 7") }; remote.store("1", base.copy(done = true))
        assertEquals(SyncOutcome.Done(), engine.sync())
        val merged = NoteFields("Pump 7", "Check seal", true)
        assertEquals(merged, fields()); assertEquals(merged, remote.notes["1"]?.fields)
        assertEquals(false, dao.get("1")?.dirty); assertNull(dao.get("1")?.lostText)
    }

    @Test fun a_real_conflict_keeps_the_losing_text() = runBlocking {
        synced(); edit { it.copy(body = "Mine") }; remote.store("1", base.copy(body = "Theirs"))
        assertEquals(SyncOutcome.Done(), engine.sync())
        assertEquals("Theirs", fields()?.body); assertEquals("Mine", dao.get("1")?.lostText)
    }

    @Test fun typing_during_the_upload_is_not_lost() = runBlocking {
        synced(); edit { it.copy(body = "First") }
        remote.duringPush = { remote.duringPush = {}; edit { it.copy(body = "Second") } }
        engine.sync(); assertEquals("Second", fields()?.body)
        engine.sync()
        assertEquals("Second", remote.notes["1"]?.fields?.body); assertEquals(false, dao.get("1")?.dirty)
        assertNull(dao.get("1")?.lostText, "Your own two edits are not a conflict")
    }

    @Test fun a_lost_answer_is_not_a_conflict_with_yourself() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "one", false)); remote.loseNextAnswer = true
        assertEquals(SyncOutcome.TryLater, engine.sync())
        edit { it.copy(body = "one two") }
        assertEquals(SyncOutcome.Done(), engine.sync())
        assertEquals("one two", remote.notes["1"]?.fields?.body); assertNull(dao.get("1")?.lostText)
    }

    @Test fun deleting_during_the_first_upload_works() = runBlocking {
        for (loseAnswer in listOf(false, true)) {
            dao.put(NoteEntity("1", "Oops", "", false)); remote.loseNextAnswer = loseAnswer
            remote.duringPush = { remote.duringPush = {}; edit { it.copy(deleted = true) } }
            engine.sync(); engine.sync()
            assertEquals(true, remote.notes["1"]?.deleted); assertNull(dao.get("1"))
            remote.notes.clear()
        }
    }

    @Test fun two_conflicts_keep_both_lost_texts() = runBlocking {
        synced()
        edit { it.copy(body = "Mine 1") }; remote.store("1", base.copy(body = "Theirs 1")); engine.sync()
        edit { it.copy(body = "Mine 2") }; remote.store("1", base.copy(body = "Theirs 2")); engine.sync()
        assertEquals("Mine 1\nMine 2", dao.get("1")?.lostText)
    }

    @Test fun gives_up_after_three_conflicts() = runBlocking {
        synced(); edit { it.copy(title = "Mine") }
        remote.beforePush = { remote.store("1", base.copy(body = "Theirs ${remote.pushes}")) }
        assertEquals(SyncOutcome.TryLater, withTimeout(5_000) { engine.sync() }); assertEquals(3, remote.pushes)
    }

    @Test fun a_pull_does_not_touch_unsent_text() = runBlocking {
        synced(); edit { it.copy(title = "bad") } // the server refuses this title
        remote.store("1", base.copy(title = "Theirs")); engine.sync()
        assertEquals("bad", fields()?.title)
    }

    @Test fun a_page_that_fails_is_fetched_again() = runBlocking {
        remote.store("1", base); remote.store("2", base); remote.breakNextPage = true
        runCatching { engine.sync() }
        assertEquals(SyncOutcome.Done(), engine.sync()); assertNotNull(dao.get("2"))
        Unit
    }

    @Test fun deletes_are_uploaded_then_forgotten() = runBlocking {
        synced(); edit { it.copy(deleted = true) }
        assertEquals(SyncOutcome.Done(), engine.sync())
        assertEquals(true, remote.notes["1"]?.deleted); assertNull(dao.get("1"))
    }

    @Test fun an_edit_beats_a_delete_on_either_side() = runBlocking {
        synced(); edit { it.copy(title = "Keep me") }; remote.store("1", base, deleted = true)
        engine.sync()
        assertEquals("Keep me", remote.notes["1"]?.fields?.title); assertEquals(false, remote.notes["1"]?.deleted)
        edit { it.copy(deleted = true) }; remote.store("1", base.copy(title = "Edited there"))
        engine.sync()
        assertEquals("Edited there", fields()?.title); assertEquals(false, dao.get("1")?.deleted)
    }

    @Test fun one_rejected_note_does_not_block_the_rest() = runBlocking {
        dao.put(NoteEntity("1", "bad", "", false)); dao.put(NoteEntity("2", "good", "", false))
        remote.store("3", base)
        assertEquals(SyncOutcome.Done(rejected = 1), engine.sync())
        assertEquals(true, dao.get("1")?.dirty); assertEquals(false, dao.get("2")?.dirty); assertNotNull(dao.get("3"))
        Unit
    }

    @Test fun failures_leave_the_work_for_later() = runBlocking {
        dao.put(NoteEntity("1", "Pump", "", false))
        remote.failure = ApiResult.Unavailable; assertEquals(SyncOutcome.TryLater, engine.sync())
        remote.failure = ApiResult.SignedOut; assertEquals(SyncOutcome.SignedOut, engine.sync())
        assertEquals(true, dao.get("1")?.dirty)
        remote.failure = null; assertEquals(SyncOutcome.Done(), engine.sync()); assertEquals(false, dao.get("1")?.dirty)
    }

    @Test fun only_one_sync_at_a_time() = runBlocking {
        repeat(4) { dao.put(NoteEntity("$it", "n$it", "", false)) }
        (1..5).map { async { engine.sync() } }.awaitAll()
        assertEquals(1, remote.maxActive); assertEquals(4, remote.pushes)
    }
}
