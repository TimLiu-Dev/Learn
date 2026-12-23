package dev.fieldnotes.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

fun notesHttpClient(engine: HttpClientEngine, store: TokenStore, baseUrl: String): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpTimeout) { requestTimeoutMillis = 20_000 }
    install(Auth) {
        bearer {
            nonCancellableRefresh = true // leaving the screen must not lose the new tokens
            loadTokens { store.read()?.toBearer() }
            refreshTokens {
                val refreshToken = store.read()?.refresh ?: return@refreshTokens null
                // An IOException here leaves this block, so the stored tokens stay as they are.
                val response = client.post("$baseUrl/v1/session") {
                    markAsRefreshTokenRequest() // stops a 401 here from starting another refresh
                    contentType(ContentType.Application.Json)
                    setBody(mapOf("refresh" to refreshToken))
                }
                when {
                    response.status.isSuccess() -> response.body<Tokens>().also { store.write(it) }.toBearer()
                    response.status == HttpStatusCode.Unauthorized -> { store.write(null); null }
                    else -> throw IOException("Refresh failed: ${response.status}")
                }
            }
        }
    }
}

private fun Tokens.toBearer() = BearerTokens(access, refresh)

class KtorNotesRemote(private val client: HttpClient, private val baseUrl: String) : NotesRemote {
    override suspend fun changes(since: String?): ApiResult<ChangesPage> = call(
        request = { client.get("$baseUrl/v1/changes") { parameter("since", since) } },
        read = { it.body() },
    )

    override suspend fun push(change: NoteChange): ApiResult<PushResult> = call(
        request = {
            client.put("$baseUrl/v1/notes/${change.id}") {
                contentType(ContentType.Application.Json)
                setBody(change)
            }
        },
        expected = setOf(HttpStatusCode.Conflict),
        read = {
            if (it.status == HttpStatusCode.Conflict) PushResult.Conflict(it.body()) else PushResult.Accepted(it.body())
        },
    )

    private suspend fun <T> call(
        request: suspend () -> HttpResponse,
        expected: Set<HttpStatusCode> = emptySet(),
        read: suspend (HttpResponse) -> T,
    ): ApiResult<T> = try {
        val response = request()
        val status = response.status
        when {
            status.isSuccess() || status in expected -> ApiResult.Ok(read(response))
            status == HttpStatusCode.Unauthorized -> ApiResult.SignedOut
            status.value >= 500 -> ApiResult.Unavailable
            else -> ApiResult.Rejected(status.value)
        }
    } catch (e: IOException) {
        ApiResult.Unavailable // Ktor's timeout exceptions are IOExceptions too
    } catch (e: ContentConvertException) {
        ApiResult.Unavailable // JSON, but not ours
    } catch (e: NoTransformationFoundException) {
        ApiResult.Unavailable // not JSON at all, like the login page of a hotel Wi-Fi
    }
}
