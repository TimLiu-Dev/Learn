package drills

import io.ktor.client.engine.mock.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.*

class Lesson18Test {
    private class MemoryStore(var tokens: Tokens?) : TokenStore {
        override suspend fun read() = tokens
        override suspend fun write(tokens: Tokens?) { this.tokens = tokens }
    }

    private fun server(validToken: String) = MockEngine { request ->
        if (request.headers[HttpHeaders.Authorization] == "Bearer $validToken") respond("hello")
        else respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
    }

    @Test fun ten_failures_refresh_once() = runTest {
        val store = MemoryStore(Tokens("old", "r1"))
        var refreshes = 0
        val client = authedClient(server("new"), store) { refreshes++; delay(50); Tokens("new", "r2") }
        val bodies = (1..10).map { async { client.get("https://api.test/x").bodyAsText() } }.awaitAll()
        assertTrue(bodies.all { it == "hello" })
        assertEquals(1, refreshes)
        assertEquals(Tokens("new", "r2"), store.tokens)
    }

    @Test fun ended_session_clears_tokens() = runTest {
        val store = MemoryStore(Tokens("old", "r1"))
        val client = authedClient(server("new"), store) { null }
        val result = apiCall({ client.get("https://api.test/x") }) { it.bodyAsText() }
        assertEquals(ApiResult.SignedOut, result)
        assertNull(store.tokens)
    }

    private suspend fun callWith(status: HttpStatusCode): ApiResult<String> {
        val client = io.ktor.client.HttpClient(MockEngine { respond("body", status) })
        return apiCall({ client.get("https://api.test/x") }) { it.bodyAsText() }
    }

    @Test fun maps_status_codes() = runTest {
        assertEquals(ApiResult.Ok("body"), callWith(HttpStatusCode.OK))
        assertEquals(ApiResult.Rejected(422), callWith(HttpStatusCode.UnprocessableEntity))
        assertEquals(ApiResult.ServerDown(503), callWith(HttpStatusCode.ServiceUnavailable))
    }

    @Test fun connection_failure_is_offline() = runTest {
        assertEquals(ApiResult.Offline, apiCall<String>({ throw IOException("no route") }) { "" })
    }

    @Test fun cancellation_passes_through() = runTest {
        assertFailsWith<CancellationException> { apiCall<String>({ throw CancellationException("bye") }) { "" } }
    }
}
