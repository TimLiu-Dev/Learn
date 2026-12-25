package com.shoptests.db

import com.shoptests.support.*
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.util.UUID

/** The answer says "created". These tests ask the database if that is true. Only for things the API cannot show. */
@Tag("api")
class OrderRowsTest {

    // GIVEN
    @Test
    fun `an order is stored with its lines`() {
        val orderId: String = Given {
            spec(requestAs(User.ana))
            header("Idempotency-Key", newKey())
            body(orderJson("HONEY-1", quantity = 3))
        } When { post("/api/orders") } Then { statusCode(201) } Extract { path("id") }

        val lines = query(
            "select sku, quantity, unit_price_cents from order_lines where order_id = ?",
            UUID.fromString(orderId),
        )

        assertThat(lines).containsExactly(mapOf("sku" to "HONEY-1", "quantity" to 3, "unit_price_cents" to 899L))
    }

    // YOUR TURN

    @Test @Disabled("your turn")
    fun `sending the same request twice stores one order`() {}

    @Test @Disabled("your turn")
    fun `ana and bo may use the same key for different orders`() {}

    @Test @Disabled("your turn: an order above 1000 dollars is declined by the demo payment provider")
    fun `a declined payment takes no stock`() {}

    @Test @Disabled("your turn: the admin cancels, see POST /api/admin/orders/{id}/cancel")
    fun `cancelling twice gives the stock back once`() {}
}
