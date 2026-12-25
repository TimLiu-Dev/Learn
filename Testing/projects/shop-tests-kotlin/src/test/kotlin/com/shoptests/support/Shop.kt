package com.shoptests.support

import io.restassured.RestAssured.given
import io.restassured.builder.RequestSpecBuilder
import io.restassured.http.ContentType
import io.restassured.specification.RequestSpecification
import java.util.UUID

/** Where the server runs. Another address: BASE_URL=http://... ./gradlew apiTest */
val baseUrl: String = System.getenv("BASE_URL") ?: "http://localhost:8080"

enum class User(val password: String) { ana("ana-pass"), bo("bo-pass"), admin("admin-pass") }

/** Signs in and returns the token. The dev server keeps it valid for 12 hours. */
fun tokenOf(user: User): String =
    given().baseUri(baseUrl).contentType(ContentType.JSON)
        .body(mapOf("username" to user.name, "password" to user.password))
        .post("/dev/login")
        .then().statusCode(200).extract().path("token")

/** What every request has in common: address, JSON, and who is calling. */
fun requestAs(user: User): RequestSpecification = RequestSpecBuilder()
    .setBaseUri(baseUrl)
    .setContentType(ContentType.JSON)
    .addHeader("Authorization", "Bearer ${tokenOf(user)}")
    .build()

/** A new key means a new order. The same key again means: this is a retry of the same order. */
fun newKey() = UUID.randomUUID().toString()

fun orderJson(sku: String, quantity: Int, promoCode: String? = null): String {
    val promo = promoCode?.let { "\"$it\"" }
    return """{"items":[{"sku":"$sku","quantity":$quantity}],"promoCode":$promo}"""
}
