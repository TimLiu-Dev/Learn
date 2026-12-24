package com.pulsecart.android.data

import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

@Serializable data class ProductDto(val sku: String, val name: String, val priceCents: Long)
@Serializable data class OrderItemDto(val sku: String, val quantity: Int)
@Serializable data class CreateOrderDto(val items: List<OrderItemDto>, val promoCode: String?)
@Serializable data class OrderDto(val id: String, val status: String, val totalCents: Long)
@Serializable data class RefreshDto(val refreshToken: String)
@Serializable data class TokensDto(val accessToken: String, val refreshToken: String)

/** The error format of the server (RFC 9457, "application/problem+json"). */
@Serializable data class ProblemDto(val title: String? = null, val detail: String? = null)

interface PulseOrderApi {
    @GET("api/catalog")
    suspend fun catalog(): List<ProductDto>

    @POST("api/orders")
    suspend fun createOrder(@Header("Idempotency-Key") key: String, @Body order: CreateOrderDto): OrderDto
}

interface AuthApi {
    @POST("api/auth/refresh")
    fun refresh(@Body body: RefreshDto): Call<TokensDto>
}

val apiJson = Json { ignoreUnknownKeys = true } // the server may add fields without breaking old apps

/** A test calls this with the address of a MockWebServer. [baseUrl] must end with a slash. */
fun createPulseOrderApi(baseUrl: String, tokens: TokenStore, timeoutMillis: Long = 10_000): PulseOrderApi {
    val plainClient = OkHttpClient.Builder().callTimeout(timeoutMillis, TimeUnit.MILLISECONDS).build()
    val authApi = retrofit(baseUrl, plainClient).create(AuthApi::class.java)
    val client = plainClient.newBuilder()
        .addInterceptor(AccessTokenInterceptor(tokens))
        .authenticator(TokenAuthenticator(tokens, authApi))
        .build()
    return retrofit(baseUrl, client).create(PulseOrderApi::class.java)
}

private fun retrofit(baseUrl: String, client: OkHttpClient) = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
    .build()
