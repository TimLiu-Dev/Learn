package com.pulsecart.android.data

import com.google.common.truth.Truth.assertThat
import com.pulsecart.domain.OrderItem
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Worked example: the real Retrofit and OkHttp code talks to a small local server that we control. */
class HttpShopTest {
    private val server = MockWebServer()
    private val tokens = TokenStore(accessToken = "access-1", refreshToken = "refresh-1")
    private lateinit var shop: HttpShop

    @Before
    fun start() {
        server.start()
        shop = HttpShop(createPulseOrderApi(server.url("/").toString(), tokens))
    }

    @After
    fun stop() = server.close()

    @Test
    fun `an accepted order is sent with token, key and items`() = runTest {
        server.enqueue(MockResponse(code = 201, body = """{"id":"o-7","status":"PENDING","totalCents":900}"""))

        val result = shop.place(OrderRequest(listOf(OrderItem("TEA-1", 2)), promoCode = null), "key-1")

        assertThat(result).isEqualTo(OrderResult.Placed("o-7", 900))
        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("POST")
        assertThat(request.url.encodedPath).isEqualTo("/api/orders")
        assertThat(request.headers["Authorization"]).isEqualTo("Bearer access-1")
        assertThat(request.headers["Idempotency-Key"]).isEqualTo("key-1")
        assertThat(request.body?.utf8()).isEqualTo("""{"items":[{"sku":"TEA-1","quantity":2}],"promoCode":null}""")
    }
}
