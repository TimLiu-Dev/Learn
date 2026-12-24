package com.pulsecart.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ModelCheckoutTest {
    private val tea = CartLine(Product("TEA-1", "Green tea", 450), 2)
    private val cart = InMemoryCart(listOf(tea))
    private val orders = ScriptedOrders()
    private var keysMade = 0
    private val checkout = CheckoutUseCase(cart, orders, newKey = { "key-${++keysMade}" })

    @Test
    fun `an empty cart is never sent`() = runTest {
        cart.lines.value = emptyList()
        assertThat(checkout(null)).isEqualTo(OrderResult.EmptyCart)
        assertThat(orders.calls).isEmpty()
    }

    @Test
    fun `an accepted order empties the cart`() = runTest {
        assertThat(checkout("SAVE10")).isEqualTo(OrderResult.Placed("o-1", 900))
        assertThat(orders.calls).containsExactly(OrderRequest(listOf(OrderItem("TEA-1", 2)), "SAVE10") to "key-1")
        assertThat(cart.lines.value).isEmpty()
    }

    @Test
    fun `a failed order keeps the cart`() = runTest {
        orders.result = OrderResult.Unavailable
        assertThat(checkout(null)).isEqualTo(OrderResult.Unavailable)
        assertThat(cart.lines.value).containsExactly(tea)
    }

    @Test
    fun `a retry of the same order repeats the key`() = runTest {
        orders.result = OrderResult.Unavailable
        checkout(null)
        checkout(null)
        assertThat(orders.calls.map { it.second }).containsExactly("key-1", "key-1")
    }

    @Test
    fun `a changed cart gets a new key`() = runTest {
        orders.result = OrderResult.Unavailable
        checkout(null)
        cart.lines.value = listOf(tea.copy(quantity = 3))
        checkout(null)
        assertThat(orders.calls.map { it.second }).containsExactly("key-1", "key-2").inOrder()
    }

    @Test
    fun `the same cart bought again is a new order`() = runTest {
        checkout(null)
        cart.lines.value = listOf(tea)
        checkout(null)
        assertThat(orders.calls.map { it.second }).containsExactly("key-1", "key-2").inOrder()
    }

    private class InMemoryCart(start: List<CartLine>) : CartRepository {
        val lines = MutableStateFlow(start)
        override fun lines() = lines
        override suspend fun add(product: Product) = error("not used here")
        override suspend fun setQuantity(sku: String, quantity: Int) = error("not used here")
        override suspend fun clear() { lines.value = emptyList() }
    }

    private class ScriptedOrders(var result: OrderResult = OrderResult.Placed("o-1", 900)) : OrderGateway {
        val calls = mutableListOf<Pair<OrderRequest, String>>()
        override suspend fun place(request: OrderRequest, idempotencyKey: String): OrderResult {
            calls += request to idempotencyKey
            return result
        }
    }
}
