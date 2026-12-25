package com.pulsecart.android.data

import au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonArrayMinLike
import au.com.dius.pact.consumer.dsl.PactDslWithProvider
import au.com.dius.pact.consumer.junit.PactProviderRule
import au.com.dius.pact.consumer.junit.PactVerification
import au.com.dius.pact.core.model.RequestResponsePact
import au.com.dius.pact.core.model.annotations.Pact
import com.google.common.truth.Truth.assertThat
import com.pulsecart.domain.Product
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/**
 * Worked example: the consumer side of a contract (lesson 0014). The app writes down which answer it needs.
 * When the test passes, Pact writes app/build/pacts/PulseCartAndroid-PulseOrder.json. The backend checks itself against it.
 */
class CatalogPactTest {
    /** Starts a small server that answers as the contract says. */
    @get:Rule val server = PactProviderRule("PulseOrder", this)

    @Pact(provider = "PulseOrder", consumer = "PulseCartAndroid")
    fun catalog(contract: PactDslWithProvider): RequestResponsePact = contract
        .given("the shop has products") // the backend prepares this before it answers
        .uponReceiving("a request for the catalog")
        .method("GET").path("/api/catalog")
        .willRespondWith()
        .status(200)
        .headers(mapOf("Content-Type" to "application/json"))
        .body(
            // A list with at least one product. "Type" means: any text or whole number is fine, the value is an example.
            newJsonArrayMinLike(1) { list ->
                list.`object` { product ->
                    product.stringType("sku", "TEA-1")
                    product.stringType("name", "Green tea")
                    product.integerType("priceCents", 450)
                }
            }.build(),
        )
        .toPact()

    @Test
    @PactVerification("PulseOrder", fragment = "catalog") // use the contract from the function catalog()
    fun `the app can read the catalog`() = runTest {
        val shop = HttpShop(createPulseOrderApi(server.url + "/", TokenStore("access-1", "refresh-1")))

        assertThat(shop.products()).containsExactly(Product("TEA-1", "Green tea", 450))
    }
}
