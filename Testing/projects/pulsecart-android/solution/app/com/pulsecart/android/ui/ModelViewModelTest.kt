package com.pulsecart.android.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.pulsecart.android.FakeCart
import com.pulsecart.android.FakeCatalog
import com.pulsecart.android.FakeOrders
import com.pulsecart.android.MainDispatcherRule
import com.pulsecart.android.TEA
import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CheckoutUseCase
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.PriceCalculator
import com.pulsecart.domain.Promo
import com.pulsecart.domain.PromoStatus
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ModelViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val now = Instant.parse("2027-03-15T12:00:00Z")
    private val promo = Promo("SAVE10", 10, minimumCents = 0, startsAt = now, endsAt = now.plusSeconds(60))
    private val prices = PriceCalculator(Clock.fixed(now, ZoneOffset.UTC), listOf(promo))
    private val cart = FakeCart(CartLine(TEA, 2))
    private val catalog = FakeCatalog()
    private val orders = FakeOrders()
    private fun viewModel() = ShopViewModel(catalog, cart, prices, CheckoutUseCase(cart, orders))

    @Test
    fun `a failed catalog can be loaded again`() = runTest {
        catalog.products = null
        val viewModel = viewModel()
        viewModel.state.test {
            advanceUntilIdle()
            assertThat(expectMostRecentItem().catalog).isEqualTo(CatalogState.Failed)
            catalog.products = listOf(TEA)
            viewModel.loadCatalog()
            advanceUntilIdle()
            assertThat(expectMostRecentItem().catalog).isEqualTo(CatalogState.Loaded(listOf(TEA)))
        }
    }

    @Test
    fun `an applied promo lowers the price and is sent with the order`() = runTest {
        val viewModel = viewModel()
        viewModel.state.test {
            viewModel.applyPromo(" SAVE10 ")
            advanceUntilIdle()
            assertThat(expectMostRecentItem().price.discountCents).isEqualTo(90)
            viewModel.placeOrder()
            advanceUntilIdle()
            assertThat(orders.requests.single().promoCode).isEqualTo("SAVE10")
            assertThat(expectMostRecentItem().promoCode).isEmpty()
        }
    }

    @Test
    fun `a promo that does not count is not sent`() = runTest {
        val viewModel = viewModel()
        viewModel.applyPromo("NOPE")
        viewModel.placeOrder()
        advanceUntilIdle()
        assertThat(orders.requests.single().promoCode).isNull()
    }

    @Test
    fun `a second tap during a slow order sends nothing`() = runTest {
        orders.delayMillis = 2_000
        val viewModel = viewModel()
        viewModel.placeOrder()
        viewModel.placeOrder()
        advanceUntilIdle()
        assertThat(orders.requests).hasSize(1)
    }

    @Test
    fun `after a failure the message is shown and a retry works`() = runTest {
        orders.result = OrderResult.OutOfStock
        val viewModel = viewModel()
        viewModel.state.test {
            viewModel.placeOrder()
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            assertThat(failed.failure).isEqualTo(OrderResult.OutOfStock)
            assertThat(failed.isPlacingOrder).isFalse()

            orders.result = OrderResult.Placed("o-2", 900)
            viewModel.placeOrder()
            advanceUntilIdle()
            val placed = expectMostRecentItem()
            assertThat(placed.screen).isEqualTo(Screen.CONFIRMED)
            assertThat(placed.placed?.orderId).isEqualTo("o-2")
            assertThat(placed.failure).isNull()
            assertThat(placed.price.promoStatus).isEqualTo(PromoStatus.None)
        }
    }
}
