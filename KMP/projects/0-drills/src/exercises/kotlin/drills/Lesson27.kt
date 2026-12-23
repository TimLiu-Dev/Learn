package drills

import kotlinx.coroutines.flow.Flow

/**
 * Write a fake good enough to replace the database in tests.
 *  - observe() emits the current list immediately, then again after every change.
 *  - Notes are sorted by title. put() replaces a note with the same id.
 *  - failNextWrite makes exactly one put() or remove() throw IllegalStateException,
 *    leaving the data unchanged.
 */
class FakeNoteStore(initial: List<NoteDto> = emptyList()) : NoteStore {
    var failNextWrite = false

    override fun observe(): Flow<List<NoteDto>> = TODO("Lesson 27")
    override suspend fun put(note: NoteDto) { TODO("Lesson 27") }
    override suspend fun remove(id: String) { TODO("Lesson 27") }
}
