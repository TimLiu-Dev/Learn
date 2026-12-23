package dev.fieldnotes

import dev.fieldnotes.demo.DemoServer
import dev.fieldnotes.model.NoteFields
import dev.fieldnotes.remote.*
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.*
import kotlin.test.*

class M1RemoteTest {
    private val server = DemoServer()
    private val store = MemoryTokenStore(server.signIn())
    private val url = "https://test"
    private val remote = KtorNotesRemote(notesHttpClient(server.engine, store, url), url)
    private val fields = NoteFields("Pump", "Check seal", false)

    @Test fun pushes_then_pulls() = runBlocking {
        val pushed = assertIs<ApiResult.Ok<PushResult>>(remote.push(NoteChange("1", 0, fields)))
        val note = assertIs<PushResult.Accepted>(pushed.value).note
        assertEquals(ApiResult.Ok(ChangesPage(listOf(note), note.version.toString())), remote.changes(null))
        assertEquals(ApiResult.Ok(ChangesPage(emptyList(), note.version.toString())), remote.changes(note.version.toString()))
    }

    @Test fun conflict_is_an_answer() = runBlocking {
        val theirs = server.editElsewhere("1", fields)
        assertEquals(ApiResult.Ok(PushResult.Conflict(theirs)), remote.push(NoteChange("1", 0, fields)))
    }

    @Test fun refreshes_once_for_many_requests() = runBlocking {
        server.expireAccessToken()
        val results = (1..8).map { async { remote.changes(null) } }.awaitAll()
        assertTrue(results.all { it is ApiResult.Ok })
        assertEquals(1, server.refreshCount)
        assertEquals("access-1-new", store.tokens?.access)
    }

    @Test fun ended_session_signs_out() = runBlocking {
        server.sessionIsValid = false
        assertEquals(ApiResult.SignedOut, remote.changes(null))
        assertNull(store.tokens)
    }

    @Test fun offline_keeps_the_tokens() = runBlocking {
        server.isOnline = false
        assertEquals(ApiResult.Unavailable, remote.changes(null))
        assertNotNull(store.tokens)
        Unit
    }

    @Test fun losing_the_connection_while_refreshing_keeps_the_tokens() = runBlocking {
        val engine = MockEngine { request ->
            if (request.url.encodedPath == "/v1/session") throw kotlinx.io.IOException("lost")
            respond("", HttpStatusCode.Unauthorized, io.ktor.http.headersOf("WWW-Authenticate", "Bearer"))
        }
        val remote = KtorNotesRemote(notesHttpClient(engine, store, url), url)
        assertEquals(ApiResult.Unavailable, remote.changes(null))
        assertNotNull(store.tokens)
        Unit
    }

    @Test fun a_wifi_login_page_is_not_an_answer() = runBlocking {
        for ((type, body) in listOf("text/html" to "<html>Welcome to our hotel</html>", "application/json" to """{"room":12}""")) {
            val portal = MockEngine { respond(body, HttpStatusCode.OK, io.ktor.http.headersOf("Content-Type", type)) }
            assertEquals(ApiResult.Unavailable, KtorNotesRemote(notesHttpClient(portal, store, url), url).changes(null))
        }
    }

    @Test fun new_tokens_are_saved_even_if_the_caller_leaves() = runBlocking {
        val refreshing = CompletableDeferred<Unit>(); val reply = CompletableDeferred<Unit>()
        val engine = MockEngine { request ->
            if (request.url.encodedPath != "/v1/session") return@MockEngine respond("", HttpStatusCode.Unauthorized, io.ktor.http.headersOf("WWW-Authenticate", "Bearer"))
            refreshing.complete(Unit); reply.await()
            respond("""{"access":"new","refresh":"new"}""", HttpStatusCode.OK, io.ktor.http.headersOf("Content-Type", "application/json"))
        }
        val screen = launch(Dispatchers.Default) { KtorNotesRemote(notesHttpClient(engine, store, url), url).changes(null) }
        withTimeout(5_000) { refreshing.await() }; screen.cancel(); reply.complete(Unit); screen.join()
        withTimeoutOrNull(2_000) { while (store.tokens?.access != "new") delay(10) }
        assertEquals("new", store.tokens?.refresh, "The server has already replaced the old one")
    }

    @Test fun rejected_and_server_errors_differ() = runBlocking {
        assertEquals(ApiResult.Rejected(422), remote.push(NoteChange("1", 0, fields.copy(title = "x".repeat(201)))))
        val broken = MockEngine { respond("", HttpStatusCode.ServiceUnavailable) }
        assertEquals(ApiResult.Unavailable, KtorNotesRemote(notesHttpClient(broken, store, url), url).changes(null))
    }
}
