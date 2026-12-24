package com.pulsecart.domain

import java.util.UUID
import kotlinx.coroutines.flow.first

/**
 * Turns the cart into an order.
 *
 * If the first try times out, the server may already have the order. So a retry of the same order
 * sends the same idempotency key, and the server answers with the first order instead of a second one.
 * A changed cart is a different order and gets a new key.
 */
class CheckoutUseCase(
    private val cart: CartRepository,
    private val orders: OrderGateway,
    private val newKey: () -> String = { UUID.randomUUID().toString() },
) {
    private var lastRequest: OrderRequest? = null
    private var lastKey = ""

    suspend operator fun invoke(promoCode: String?): OrderResult {
        val lines = cart.lines().first()
        if (lines.isEmpty()) return OrderResult.EmptyCart

        val request = OrderRequest(lines.map { OrderItem(it.product.sku, it.quantity) }, promoCode)
        if (request != lastRequest) {
            lastRequest = request
            lastKey = newKey()
        }
        val result = orders.place(request, lastKey)
        if (result is OrderResult.Placed) {
            cart.clear()
            lastRequest = null
        }
        return result
    }
}
