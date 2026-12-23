package drills

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeNoteStore(initial: List<NoteDto> = emptyList()) : NoteStore {
    var failNextWrite = false
    private val notes = MutableStateFlow(initial.associateBy { it.id })

    override fun observe(): Flow<List<NoteDto>> = notes.map { it.values.sortedBy(NoteDto::title) }

    override suspend fun put(note: NoteDto) {
        failIfAsked()
        notes.update { it + (note.id to note) }
    }

    override suspend fun remove(id: String) {
        failIfAsked()
        notes.update { it - id }
    }

    private fun failIfAsked() {
        if (failNextWrite) {
            failNextWrite = false
            error("Write failed (requested by the test)")
        }
    }
}
