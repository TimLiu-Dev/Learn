package drills

import io.ktor.client.HttpClient

/**
 * GET {baseUrl}/v1/notes?limit=50&cursor=...
 *  - leave the cursor parameter out completely when cursor is null
 *  - loadAll() follows nextCursor until it is null and returns every note in order
 */
class NotesApi(private val client: HttpClient, private val baseUrl: String) {
    suspend fun page(cursor: String?): NotePage = TODO("Lesson 16")

    suspend fun loadAll(): List<NoteDto> = TODO("Lesson 16")
}
