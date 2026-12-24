package ex10

import java.util.concurrent.TimeUnit
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** The first token is "token-0", after one refresh it is "token-1". */
class FakeTokens : TokenStore {
    var refreshCount = 0
    override fun token() = "token-$refreshCount"
    override fun refresh() { refreshCount++ }
}

/** Exercise 10. The code under test: production/src/main/kotlin/ex10/OrdersApi.kt */
class Ex10OrdersApiTest {

    private val server = MockWebServer() // a real HTTP server on your own machine
    private val tokens = FakeTokens()
    private val client = OkHttpClient.Builder().readTimeout(200, TimeUnit.MILLISECONDS).build()
    private lateinit var api: OrdersApi

    @BeforeEach
    fun startServer() {
        server.start()
        api = OrdersApi(server.url("/"), client, tokens)
    }

    @AfterEach
    fun stopServer() = server.close()

    // Worked example: enqueue the answer, make the call, check the result and what was sent.
    @Test
    fun `200 reads the order`() {
        server.enqueue(MockResponse(body = """{"id":"o-1","total_cents":2100}"""))

        val result = api.order("o-1")

        assertThat(result).isEqualTo(OrderResult.Success(Order("o-1", totalCents = 2100)))
        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.url.encodedPath).isEqualTo("/orders/o-1")
    }

    // TODO
    //  - the request carries the header Authorization: Bearer token-0 (request.headers["Authorization"])
    //  - 401 and then 200: one refresh, and the second request carries token-1
    //  - 401 twice: HttpError(401) after exactly two requests and one refresh, no endless loop
    //  - 429 with Retry-After: MockResponse(code = 429, headers = headersOf("Retry-After", "7"))
    //    The import is okhttp3.Headers.Companion.headersOf
    //  - 429 without that header
    //  - broken JSON                     (PIT has no mutant for this one. Write it anyway.)
    //  - another code, for example 503
    //  - no answer in time               (PIT has no mutant for this one either.)
    //    MockResponse.Builder().headersDelay(5, TimeUnit.SECONDS).build(); the client gives up after 200 ms
    //  Bonus: after a 503 with a body, client.connectionPool.idleConnectionCount() is 1. Why does that matter?
}
