package com.shoptests

import com.shoptests.support.*
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.*
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasKey
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

@Tag("api")
class ModelApiTest {
    private fun order(user: User, body: String, key: String = newKey()) =
        given().spec(requestAs(user)).header("Idempotency-Key", key).body(body).post("/api/orders")

    private fun placed(user: User, body: String, key: String = newKey()): String =
        order(user, body, key).then().statusCode(201).extract().path("id")

    private fun stockOf(sku: String) = query("select stock from products where sku = ?", sku).single()["stock"] as Int

    @ParameterizedTest
    @ValueSource(ints = [0, 100])
    fun `a quantity outside 1 to 99 is refused with 400 and the answer names the field`(quantity: Int) {
        Given {
            spec(requestAs(User.ana))
            header("Idempotency-Key", newKey())
            body(orderJson("TEA-1", quantity))
        } When {
            post("/api/orders")
        } Then {
            statusCode(400)
            contentType(startsWith("application/problem+json"))
            body("errors", hasKey("items[0].quantity"))
        }
    }

    @Test
    fun `without a token the answer is 401`() {
        given().baseUri(baseUrl).contentType(ContentType.JSON).header("Idempotency-Key", newKey())
            .body(orderJson("TEA-1", 1)).post("/api/orders").then().statusCode(401)
    }

    @Test
    fun `bo cannot read an order of ana`() {
        val id = placed(User.ana, orderJson("TEA-1", 1))
        given().spec(requestAs(User.bo)).get("/api/orders/{id}", id).then().statusCode(404)
    }

    @Test
    fun `a customer cannot read the admin list`() {
        given().spec(requestAs(User.ana)).get("/api/admin/orders").then().statusCode(403)
    }

    @ParameterizedTest
    @CsvSource(
        "COFFEE-1, 2, SAVE10,  2339", // 25.98 minus 2.598, the discount is rounded down to 2.59
        "HONEY-1,  4, FIVEOFF, 3096", // 35.96 minus 5.00
        "HONEY-1,  3, FIVEOFF, 2697", // 26.97 is below 30.00: no discount
    )
    fun `promo codes`(sku: String, quantity: Int, code: String, totalCents: Int) {
        order(User.ana, orderJson(sku, quantity, code)).then().statusCode(201).body("totalCents", equalTo(totalCents))
    }

    @Test
    fun `sending the same request twice stores one order`() {
        val key = newKey()
        val first = placed(User.ana, orderJson("TEA-1", 1), key)
        val second = placed(User.ana, orderJson("TEA-1", 1), key)

        assertThat(second).isEqualTo(first)
        assertThat(query("select id from orders where idempotency_key = ?", key)).hasSize(1)
    }

    @Test
    fun `ana and bo may use the same key for different orders`() {
        val key = newKey()
        val anas = placed(User.ana, orderJson("TEA-1", 1), key)
        val bos = placed(User.bo, orderJson("TEA-1", 1), key)

        assertThat(bos).isNotEqualTo(anas)
        assertThat(query("select customer_id from orders where idempotency_key = ? order by customer_id", key).map { it["customer_id"] })
            .containsExactly("ana", "bo")
    }

    // The next two compare stock before and after. That only works because JUnit runs these tests one after another.
    @Test
    fun `a declined payment takes no stock`() {
        val before = stockOf("COFFEE-1")
        order(User.ana, orderJson("COFFEE-1", 99)).then().statusCode(402) // 1286.01, above the limit of the demo provider
        assertThat(stockOf("COFFEE-1")).isEqualTo(before)
    }

    @Test
    fun `cancelling twice gives the stock back once`() {
        val before = stockOf("HONEY-1")
        val id = placed(User.ana, orderJson("HONEY-1", 2))
        val admin = requestAs(User.admin)

        given().spec(admin).post("/api/admin/orders/{id}/cancel", id).then().statusCode(200)
        given().spec(admin).post("/api/admin/orders/{id}/cancel", id).then().statusCode(409)

        assertThat(stockOf("HONEY-1")).isEqualTo(before)
        assertThat(query("select status from orders where id = ?", UUID.fromString(id)).single()["status"]).isEqualTo("CANCELLED")
    }
}
