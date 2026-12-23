package dev.fieldnotes.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine

/**
 * MILESTONE 1 - networking (lessons 16 to 18)
 *
 * notesHttpClient: install ContentNegotiation (ignoreUnknownKeys), HttpTimeout, and Auth with bearer tokens.
 *  - Refresh with POST {baseUrl}/v1/session, the refresh token as the JSON body, reply = Tokens.
 *  - Save new tokens to the store. If the session is over (401), write null.
 *  - If the refresh fails because there is no connection, KEEP the old tokens.
 *  - If the screen closes during a refresh, the new tokens must still be saved (nonCancellableRefresh).
 *
 * KtorNotesRemote: see DemoServer for the three endpoints.
 *  - 409 is an expected answer (PushResult.Conflict), not an error.
 *  - IOException and 5xx -> Unavailable, 401 -> SignedOut, other 4xx -> Rejected.
 *  - A 200 whose body is not our JSON, like the login page of a hotel Wi-Fi -> Unavailable.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M1*"
 */
fun notesHttpClient(engine: HttpClientEngine, store: TokenStore, baseUrl: String): HttpClient = HttpClient(engine)

class KtorNotesRemote(private val client: HttpClient, private val baseUrl: String) : NotesRemote {
    override suspend fun changes(since: String?): ApiResult<ChangesPage> = ApiResult.Unavailable
    override suspend fun push(change: NoteChange): ApiResult<PushResult> = ApiResult.Unavailable
}
