package com.pulsecart.android.data

import com.pulsecart.domain.CatalogSource
import com.pulsecart.domain.OrderGateway
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Product
import java.io.IOException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** The real server: turns HTTP answers into results the domain understands. */
class HttpShop(private val api: PulseOrderApi) : CatalogSource, OrderGateway {

    override suspend fun products(): List<Product> = try {
        api.catalog().map { Product(it.sku, it.name, it.priceCents) }
    } catch (e: HttpException) {
        throw IOException("The catalog answered HTTP ${e.code()}", e)
    } catch (e: SerializationException) {
        throw IOException("The catalog answer was not the JSON we expect", e)
    }

    override suspend fun place(request: OrderRequest, idempotencyKey: String): OrderResult = try {
        val body = CreateOrderDto(request.items.map { OrderItemDto(it.sku, it.quantity) }, request.promoCode)
        val order = api.createOrder(idempotencyKey, body)
        OrderResult.Placed(order.id, order.totalCents)
    } catch (e: HttpException) {
        e.toFailure()
    } catch (_: SerializationException) {
        OrderResult.Unavailable
    } catch (_: IOException) {
        OrderResult.Unavailable
    }

    private fun HttpException.toFailure(): OrderResult.Failure = when (code()) {
        400 -> OrderResult.Invalid(problemDetail())
        401 -> OrderResult.SignedOut
        402 -> OrderResult.PaymentDeclined
        409 -> OrderResult.OutOfStock
        429 -> OrderResult.RateLimited(
            // Retry-After can also be a date. This app only reads seconds and otherwise waits a minute.
            retryAfterSeconds = response()?.headers()?.get("Retry-After")?.toLongOrNull() ?: 60,
        )
        else -> OrderResult.Unavailable
    }

    private fun HttpException.problemDetail(): String = try {
        val problem = apiJson.decodeFromString<ProblemDto>(response()?.errorBody()?.string().orEmpty())
        problem.detail ?: problem.title.orEmpty()
    } catch (_: SerializationException) {
        "" // for example an HTML error page from a proxy
    }
}
