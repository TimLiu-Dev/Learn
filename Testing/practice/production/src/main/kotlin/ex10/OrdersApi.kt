package ex10

import java.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

@Serializable
data class Order(val id: String, @SerialName("total_cents") val totalCents: Int)

sealed interface OrderResult {
    data class Success(val order: Order) : OrderResult
    data class RateLimited(val retryAfterSeconds: Int) : OrderResult
    data class HttpError(val code: Int) : OrderResult
    data object BadJson : OrderResult
    data object NoConnection : OrderResult
}

/** Holds the login token. [refresh] asks the server for a new one. */
interface TokenStore {
    fun token(): String
    fun refresh()
}

/** GET /orders/{id}. After a 401 the token is refreshed and the call is repeated, one time only. */
class OrdersApi(
    private val baseUrl: HttpUrl,
    private val client: OkHttpClient,
    private val tokens: TokenStore,
) {
    fun order(id: String): OrderResult = try {
        var response = send(id)
        if (response.code == 401) {
            response.close()
            tokens.refresh()
            response = send(id)
        }
        response.use { read(it) }
    } catch (e: IOException) { // also covers timeouts: SocketTimeoutException is an IOException
        OrderResult.NoConnection
    }

    private fun send(id: String): Response {
        val url = baseUrl.newBuilder().addPathSegment("orders").addPathSegment(id).build()
        val request = Request.Builder().url(url).header("Authorization", "Bearer ${tokens.token()}").build()
        return client.newCall(request).execute()
    }

    private fun read(response: Response): OrderResult = when (response.code) {
        200 -> try {
            OrderResult.Success(Json.decodeFromString<Order>(response.body.string()))
        } catch (e: SerializationException) {
            OrderResult.BadJson
        }
        429 -> OrderResult.RateLimited(response.header("Retry-After")?.toIntOrNull() ?: 60)
        else -> OrderResult.HttpError(response.code)
    }
}
