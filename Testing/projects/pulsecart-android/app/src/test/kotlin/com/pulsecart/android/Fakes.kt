package com.pulsecart.android

import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CartRepository
import com.pulsecart.domain.CatalogSource
import com.pulsecart.domain.OrderGateway
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Product
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

// Small fakes for your tests. They work, but keep everything in memory.

val TEA = Product("TEA-1", "Green tea", 450)
val HONEY = Product("HONEY-1", "Wild honey", 899)

class FakeCart(vararg lines: CartLine) : CartRepository {
    private val stored = MutableStateFlow(lines.toList())

    override fun lines() = stored
    override suspend fun add(product: Product) {
        val quantity = stored.value.find { it.product == product }?.quantity ?: 0
        stored.update { lines -> lines.filter { it.product != product } + CartLine(product, quantity + 1) }
    }
    override suspend fun setQuantity(sku: String, quantity: Int) = stored.update { lines ->
        lines.map { if (it.product.sku == sku) it.copy(quantity = quantity) else it }.filter { it.quantity > 0 }
    }
    override suspend fun clear() = stored.update { emptyList() }
}

/** Set [products] to null to make the catalog fail. */
class FakeCatalog(var products: List<Product>? = listOf(TEA, HONEY)) : CatalogSource {
    override suspend fun products() = products ?: throw IOException("offline")
}

/** Answers with [result] and remembers every call. Set [delayMillis] for a slow server (virtual time, so the test stays fast). */
class FakeOrders(var result: OrderResult = OrderResult.Placed("order-1", 450)) : OrderGateway {
    val requests = mutableListOf<OrderRequest>()
    val keys = mutableListOf<String>()
    var delayMillis = 0L

    override suspend fun place(request: OrderRequest, idempotencyKey: String): OrderResult {
        requests += request
        keys += idempotencyKey
        delay(delayMillis)
        return result
    }
}
