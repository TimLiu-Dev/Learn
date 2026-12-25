package com.pulsecart.android.data

import au.com.dius.pact.consumer.dsl.PactDslWithProvider
import au.com.dius.pact.consumer.junit.PactProviderRule
import au.com.dius.pact.consumer.junit.PactVerification
import au.com.dius.pact.core.model.RequestResponsePact
import au.com.dius.pact.core.model.annotations.Pact
import com.google.common.truth.Truth.assertThat
import com.pulsecart.domain.OrderItem
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** The backend side of this is PulseOrderPactSolutionTest in pulseorder-spring-boot/solution. */
class ModelOrderPactTest {
    @get:Rule val server = PactProviderRule("PulseOrder", this)

    @Pact(provider = "PulseOrder", consumer = "PulseCartAndroid")
    fun soldOut(contract: PactDslWithProvider): RequestResponsePact = contract
        .given("MUG-1 is sold out")
        .uponReceiving("an order for a mug that is sold out")
        .method("POST").path("/api/orders")
        .headers(mapOf("Authorization" to "Bearer access-1", "Idempotency-Key" to "key-1"))
        .body("""{"items":[{"sku":"MUG-1","quantity":1}],"promoCode":null}""", "application/json")
        .willRespondWith()
        .status(409) // no body: the app does not read it, so the contract does not ask for it
        .toPact()

    @Test
    @PactVerification("PulseOrder", fragment = "soldOut")
    fun `a sold out product is shown as out of stock`() = runTest {
        val shop = HttpShop(createPulseOrderApi(server.url + "/", TokenStore("access-1", "refresh-1")))

        val result = shop.place(OrderRequest(listOf(OrderItem("MUG-1", 1)), promoCode = null), "key-1")

        assertThat(result).isEqualTo(OrderResult.OutOfStock)
    }
}
