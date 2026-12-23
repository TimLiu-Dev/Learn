package dev.fieldnotes.demo

import dev.fieldnotes.model.NoteFields
import dev.fieldnotes.remote.ChangesPage
import dev.fieldnotes.remote.NoteChange
import dev.fieldnotes.remote.NoteDto
import dev.fieldnotes.remote.Tokens
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

/**
 * A tiny backend that lives inside the app, so the project runs without any server.
 * It speaks real HTTP through Ktor's MockEngine. To use a real backend, change only the engine and URL.
 *
 *  POST /v1/session          body: refresh token        -> 200 Tokens | 401
 *  GET  /v1/changes?since=C                             -> 200 ChangesPage
 *  PUT  /v1/notes/{id}       body: NoteChange           -> 200 NoteDto | 409 NoteDto (current) | 422
 */
class DemoServer {
    var isOnline = true
    var pageSize = 50
    var sessionIsValid = true
    var refreshCount = 0; private set

    private val notes = LinkedHashMap<String, NoteDto>()
    private var clock = 0L
    private var accessGeneration = 0
    private val access get() = if (accessGeneration == 0) "access-0" else "access-$accessGeneration-new"

    fun signIn(): Tokens { sessionIsValid = true; return Tokens(access, "refresh-1") }
    fun expireAccessToken() { accessGeneration++ }

    /** Pretend another device changed something. */
    fun editElsewhere(id: String, fields: NoteFields, deleted: Boolean = false): NoteDto = store(id, fields, deleted)
    fun stored(id: String): NoteDto? = notes[id]

    val engine = MockEngine { request -> handle(request) }

    private suspend fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        if (!isOnline) throw IOException("Demo server is offline")
        val path = request.url.encodedPath
        val body = request.body.toByteArray().decodeToString()
        if (path == "/v1/session") {
            if (!sessionIsValid || "refresh-1" !in body) return unauthorized()
            refreshCount++
            return json(HttpStatusCode.OK, Json.encodeToString(Tokens(access, "refresh-1")))
        }
        if (!sessionIsValid || request.headers[HttpHeaders.Authorization] != "Bearer $access") return unauthorized()
        return when {
            path == "/v1/changes" -> json(HttpStatusCode.OK, Json.encodeToString(changes(request.url.parameters["since"])))
            path.startsWith("/v1/notes/") && request.method == HttpMethod.Put -> push(Json.decodeFromString(body))
            else -> respond("", HttpStatusCode.NotFound)
        }
    }

    private fun MockRequestHandleScope.push(change: NoteChange): HttpResponseData {
        val current = notes[change.id]
        return when {
            change.fields.title.length > 200 -> respond("Title too long", HttpStatusCode.UnprocessableEntity)
            (current?.version ?: 0) != change.baseVersion ->
                json(HttpStatusCode.Conflict, Json.encodeToString(current ?: NoteDto(change.id, 0, change.fields, true)))
            else -> json(HttpStatusCode.OK, Json.encodeToString(store(change.id, change.fields, change.deleted)))
        }
    }

    private fun changes(since: String?): ChangesPage {
        val after = since?.toLongOrNull() ?: 0
        val newer = notes.values.filter { it.version > after }.sortedBy { it.version }
        val page = newer.take(pageSize)
        return ChangesPage(page, (page.lastOrNull()?.version ?: after).toString(), hasMore = newer.size > page.size)
    }

    private fun store(id: String, fields: NoteFields, deleted: Boolean) =
        NoteDto(id, ++clock, fields, deleted).also { notes[id] = it }

    private fun MockRequestHandleScope.unauthorized() =
        respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))

    private fun MockRequestHandleScope.json(status: HttpStatusCode, body: String) =
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
}
