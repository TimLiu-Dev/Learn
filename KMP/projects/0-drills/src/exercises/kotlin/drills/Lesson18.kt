package drills

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.statement.HttpResponse

/**
 * Build a client that sends "Authorization: Bearer <access>" and refreshes on a 401.
 *  - refresh(oldRefreshToken) returns new tokens, or null when the session is over.
 *  - Save new tokens to the store. When the session is over, write null to the store.
 *  - Ten requests failing together must cause ONE refresh.
 * Use the Auth plugin's bearer provider.
 */
fun authedClient(
    engine: HttpClientEngine,
    store: TokenStore,
    refresh: suspend (refreshToken: String) -> Tokens?,
): HttpClient = TODO("Lesson 18")

/**
 * Run a request and translate the outcome:
 *  2xx -> Ok, 401 -> SignedOut, other 4xx -> Rejected, 5xx -> ServerDown, IOException -> Offline.
 * CancellationException must pass through.
 */
suspend fun <T> apiCall(request: suspend () -> HttpResponse, read: suspend (HttpResponse) -> T): ApiResult<T> =
    TODO("Lesson 18")
