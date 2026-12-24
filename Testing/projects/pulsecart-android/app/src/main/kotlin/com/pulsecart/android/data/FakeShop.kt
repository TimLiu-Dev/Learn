package com.pulsecart.android.data

import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CatalogSource
import com.pulsecart.domain.OrderGateway
import com.pulsecart.domain.OrderRequest
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.PriceCalculator
import com.pulsecart.domain.Product
import kotlinx.coroutines.delay

/** Stands in for the server, so the app runs without a backend. The last product is always out of stock. */
class FakeShop(private val prices: PriceCalculator) : CatalogSource, OrderGateway {
    private val orders = mutableMapOf<String, OrderResult.Placed>()

    override suspend fun products(): List<Product> {
        delay(300)
        return CATALOG
    }

    override suspend fun place(request: OrderRequest, idempotencyKey: String): OrderResult {
        delay(500)
        if (request.items.any { it.sku == SOLD_OUT.sku }) return OrderResult.OutOfStock
        return orders.getOrPut(idempotencyKey) {
            val lines = request.items.map { item -> CartLine(CATALOG.first { it.sku == item.sku }, item.quantity) }
            OrderResult.Placed("demo-${orders.size + 1}", prices.price(lines, request.promoCode).totalCents)
        }
    }

    private companion object {
        val SOLD_OUT = Product("MUG-1", "Travel mug", 1_850)
        val CATALOG = listOf(
            Product("TEA-1", "Green tea", 450),
            Product("COFFEE-1", "Coffee beans", 1_299),
            Product("HONEY-1", "Wild honey", 899),
            SOLD_OUT,
        )
    }
}
