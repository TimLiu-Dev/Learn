package com.shoptests.api

import com.shoptests.support.*
import io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("api")
class OrderApiTest {

    // GIVEN: read it, run it, break it once on purpose.
    @Test
    fun `an order is created and can be read back`() {
        val ana = requestAs(User.ana)

        val orderId: String = Given {
            spec(ana)
            header("Idempotency-Key", newKey())
            body(orderJson("TEA-1", quantity = 2))
        } When {
            post("/api/orders")
        } Then {
            log().ifValidationFails() // prints the response, but only when a check fails
            statusCode(201)
            body(matchesJsonSchemaInClasspath("order-schema.json"))
            body("totalCents", equalTo(900)) // 2 x 4.50, worked out by hand
        } Extract {
            path("id")
        }

        Given { spec(ana) } When { get("/api/orders/{id}", orderId) } Then {
            statusCode(200)
            body("totalCents", equalTo(900))
        }
    }

    // YOUR TURN: remove @Disabled and write the test. The rules are in the README of PulseOrder ("What the app promises").

    @Test @Disabled("your turn")
    fun `quantity 0 is refused with 400 and the answer names the field`() {}

    @Test @Disabled("your turn")
    fun `without a token the answer is 401`() {}

    @Test @Disabled("your turn")
    fun `bo cannot read an order of ana`() {}

    @Test @Disabled("your turn")
    fun `a customer cannot read the admin list`() {}

    @Test @Disabled("your turn")
    fun `SAVE10 rounds the discount down`() {}

    @Test @Disabled("your turn")
    fun `FIVEOFF needs at least 30 dollars`() {}
}
