package ex10

import java.util.concurrent.TimeUnit
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FakeTokens : TokenStore {
    var refreshCount = 0
    override fun token() = "token-$refreshCount"
    override fun refresh() { refreshCount++ }
}

class Ex10OrdersApiTest {

    private val server = MockWebServer()
    private val tokens = FakeTokens()
    private val client = OkHttpClient.Builder().readTimeout(200, TimeUnit.MILLISECONDS).build()
    private val goodOrder = MockResponse(body = """{"id":"o-1","total_cents":2100}""")
    private lateinit var api: OrdersApi

    @BeforeEach
    fun startServer() {
        server.start()
        api = OrdersApi(server.url("/"), client, tokens)
    }

    @AfterEach
    fun stopServer() = server.close()

    @Test
    fun `200 sends the token and reads the order`() {
        server.enqueue(goodOrder)

        val result = api.order("o-1")

        assertThat(result).isEqualTo(OrderResult.Success(Order("o-1", totalCents = 2100)))
        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.url.encodedPath).isEqualTo("/orders/o-1")
        assertThat(request.headers["Authorization"]).isEqualTo("Bearer token-0")
        assertThat(tokens.refreshCount).isEqualTo(0)
    }

    @Test
    fun `401 refreshes the token and repeats the call`() {
        server.enqueue(MockResponse(code = 401))
        server.enqueue(goodOrder)

        val result = api.order("o-1")

        assertThat(result).isInstanceOf(OrderResult.Success::class.java)
        assertThat(server.takeRequest().headers["Authorization"]).isEqualTo("Bearer token-0")
        assertThat(server.takeRequest().headers["Authorization"]).isEqualTo("Bearer token-1")
    }

    @Test
    fun `a second 401 does not refresh again`() {
        server.enqueue(MockResponse(code = 401))
        server.enqueue(MockResponse(code = 401))

        val result = api.order("o-1")

        assertThat(result).isEqualTo(OrderResult.HttpError(401))
        assertThat(tokens.refreshCount).isEqualTo(1)
        assertThat(server.requestCount).isEqualTo(2)
    }

    @Test
    fun `429 reports how long to wait`() {
        server.enqueue(MockResponse(code = 429, headers = headersOf("Retry-After", "7")))

        assertThat(api.order("o-1")).isEqualTo(OrderResult.RateLimited(retryAfterSeconds = 7))
        assertThat(server.requestCount).isEqualTo(1)
    }

    @Test
    fun `429 without Retry-After waits a minute`() {
        server.enqueue(MockResponse(code = 429))

        assertThat(api.order("o-1")).isEqualTo(OrderResult.RateLimited(retryAfterSeconds = 60))
    }

    @Test
    fun `broken JSON is reported, not thrown`() {
        server.enqueue(MockResponse(body = """{"id":"o-1","total_"""))

        assertThat(api.order("o-1")).isEqualTo(OrderResult.BadJson)
    }

    @Test
    fun `other codes are reported as they are`() {
        server.enqueue(MockResponse(code = 503))

        assertThat(api.order("o-1")).isEqualTo(OrderResult.HttpError(503))
    }

    // Real time is fine here: the timeout is the thing under test, and the client's limit is only 200 ms.
    @Test
    fun `a server that never answers is reported as no connection`() {
        server.enqueue(MockResponse.Builder().headersDelay(5, TimeUnit.SECONDS).build())

        assertThat(api.order("o-1")).isEqualTo(OrderResult.NoConnection)
    }

    // An open response keeps its connection busy. Enough of those and the app runs out of connections.
    @Test
    fun `gives the connection back after an error`() {
        server.enqueue(MockResponse(code = 503, body = "try later"))

        api.order("o-1")

        assertThat(client.connectionPool.idleConnectionCount()).isEqualTo(1)
    }
}
