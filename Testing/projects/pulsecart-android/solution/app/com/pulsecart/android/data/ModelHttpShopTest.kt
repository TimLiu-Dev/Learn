package com.pulsecart.android.data

import com.google.common.truth.Truth.assertThat
import com.pulsecart.domain.OrderItem
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Product
import java.io.IOException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ModelHttpShopTest {
    private val server = MockWebServer()
    private val tokens = TokenStore("access-1", "refresh-1")
    private val order = OrderRequest(listOf(OrderItem("TEA-1", 2)), promoCode = null)
    private lateinit var shop: HttpShop

    @Before
    fun start() {
        server.start()
        // One second is long for a local server and short enough for the timeout test.
        shop = HttpShop(createPulseOrderApi(server.url("/").toString(), tokens, timeoutMillis = 1_000))
    }

    @After
    fun stop() = server.close()

    private fun answer(code: Int, body: String = "", vararg headers: String) =
        server.enqueue(MockResponse(code, headersOf(*headers), body))

    @Test
    fun `an expired token is refreshed once and the order is sent again with the same key`() = runTest {
        answer(401)
        answer(200, """{"accessToken":"access-2","refreshToken":"refresh-2"}""")
        answer(201, """{"id":"o-7","status":"PENDING","totalCents":900}""")

        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.Placed("o-7", 900))

        server.takeRequest()
        val refresh = server.takeRequest()
        assertThat(refresh.url.encodedPath).isEqualTo("/api/auth/refresh")
        assertThat(refresh.body?.utf8()).isEqualTo("""{"refreshToken":"refresh-1"}""")
        val retry = server.takeRequest()
        assertThat(retry.headers["Authorization"]).isEqualTo("Bearer access-2")
        assertThat(retry.headers["Idempotency-Key"]).isEqualTo("key-1")
        assertThat(tokens.refreshToken).isEqualTo("refresh-2")
    }

    @Test
    fun `when the new token is refused too the user is signed out`() = runTest {
        answer(401)
        answer(200, """{"accessToken":"access-2","refreshToken":"refresh-2"}""")
        answer(401)

        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.SignedOut)
        assertThat(server.requestCount).isEqualTo(3)
    }

    @Test
    fun `when the refresh is refused the user is signed out`() = runTest {
        answer(401)
        answer(401)
        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.SignedOut)
    }

    @Test
    fun `a 429 tells how long to wait`() = runTest {
        answer(429, "", "Retry-After", "7")
        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.RateLimited(7))
    }

    @Test
    fun `a 429 without a number of seconds waits a minute`() = runTest {
        answer(429)
        answer(429, "", "Retry-After", "Wed, 21 Oct 2027 07:28:00 GMT")
        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.RateLimited(60))
        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.RateLimited(60))
    }

    @Test
    fun `error codes become the right results`() = runTest {
        answer(400, """{"title":"Bad Request","detail":"quantity must be at least 1"}""")
        answer(400, "<html>Bad Request</html>")
        answer(402)
        answer(409)
        answer(502, "<html>Bad Gateway</html>")
        assertThat(shop.place(order, "a")).isEqualTo(OrderResult.Invalid("quantity must be at least 1"))
        assertThat(shop.place(order, "b")).isEqualTo(OrderResult.Invalid(""))
        assertThat(shop.place(order, "c")).isEqualTo(OrderResult.PaymentDeclined)
        assertThat(shop.place(order, "d")).isEqualTo(OrderResult.OutOfStock)
        assertThat(shop.place(order, "e")).isEqualTo(OrderResult.Unavailable)
    }

    @Test
    fun `a server that never answers is unavailable`() = runTest {
        assertThat(shop.place(order, "key-1")).isEqualTo(OrderResult.Unavailable) // nothing enqueued
    }

    @Test
    fun `the catalog ignores new fields and fails with an IOException`() = runTest {
        answer(200, """[{"sku":"TEA-1","name":"Green tea","priceCents":450,"colour":"green"}]""")
        answer(500)
        assertThat(shop.products()).containsExactly(Product("TEA-1", "Green tea", 450))
        try {
            shop.products()
            fail("expected an IOException")
        } catch (e: IOException) {
            assertThat(e).hasMessageThat().contains("500")
        }
    }
}
