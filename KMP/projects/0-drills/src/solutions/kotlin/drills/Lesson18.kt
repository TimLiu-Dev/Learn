package drills

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.io.IOException

fun authedClient(
    engine: HttpClientEngine,
    store: TokenStore,
    refresh: suspend (refreshToken: String) -> Tokens?,
): HttpClient = HttpClient(engine) {
    install(Auth) {
        bearer {
            nonCancellableRefresh = true // leaving the screen must not lose the new tokens
            loadTokens { store.read()?.let { BearerTokens(it.access, it.refresh) } }
            refreshTokens {
                val new = oldTokens?.refreshToken?.let { refresh(it) }
                store.write(new)
                new?.let { BearerTokens(it.access, it.refresh) }
            }
        }
    }
}

suspend fun <T> apiCall(request: suspend () -> HttpResponse, read: suspend (HttpResponse) -> T): ApiResult<T> =
    try {
        val response = request()
        val code = response.status.value
        when {
            response.status.isSuccess() -> ApiResult.Ok(read(response))
            code == 401 -> ApiResult.SignedOut
            code >= 500 -> ApiResult.ServerDown(code)
            else -> ApiResult.Rejected(code)
        }
    } catch (e: IOException) {
        // Only connection problems. CancellationException is not an IOException, so it passes through.
        ApiResult.Offline
    }
