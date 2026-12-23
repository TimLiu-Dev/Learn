package drills

import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class Lesson16Test {
    private val seen = mutableListOf<HttpRequestData>()
    private val client = HttpClient(MockEngine { request ->
        seen += request
        val body = when (request.url.parameters["cursor"]) {
            null -> """{"items":[{"id":"1","title":"A"}],"nextCursor":"p2"}"""
            "p2" -> """{"items":[{"id":"2","title":"B"}],"nextCursor":"p3"}"""
            else -> """{"items":[{"id":"3","title":"C"}]}"""
        }
        respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
    }) { install(ContentNegotiation) { json() } }
    private val api = NotesApi(client, "https://api.test")

    @Test fun first_page_has_no_cursor() = runTest {
        assertEquals(NotePage(listOf(NoteDto("1", "A")), "p2"), api.page(null))
        val url = seen.single().url
        assertEquals("/v1/notes", url.encodedPath)
        assertEquals("50", url.parameters["limit"])
        assertFalse("cursor" in url.parameters)
        assertEquals(HttpMethod.Get, seen.single().method)
    }

    @Test fun follows_every_page() = runTest {
        assertEquals(listOf("1", "2", "3"), api.loadAll().map { it.id })
        assertEquals(listOf(null, "p2", "p3"), seen.map { it.url.parameters["cursor"] })
    }
}
