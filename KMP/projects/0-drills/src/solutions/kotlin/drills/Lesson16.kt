package drills

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class NotesApi(private val client: HttpClient, private val baseUrl: String) {
    suspend fun page(cursor: String?): NotePage =
        client.get("$baseUrl/v1/notes") {
            parameter("limit", 50)
            parameter("cursor", cursor) // Ktor skips null parameters
        }.body()

    suspend fun loadAll(): List<NoteDto> = buildList {
        var cursor: String? = null
        do {
            val page = page(cursor)
            addAll(page.items)
            cursor = page.nextCursor
        } while (cursor != null)
    }
}
