package com.pulsecart.android.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.pulsecart.android.FakeCart
import com.pulsecart.android.FakeCatalog
import com.pulsecart.android.FakeOrders
import com.pulsecart.android.HONEY
import com.pulsecart.android.MainDispatcherRule
import com.pulsecart.android.TEA
import com.pulsecart.domain.CheckoutUseCase
import com.pulsecart.domain.PriceCalculator
import java.time.Clock
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** Worked example: a ViewModel test. Turbine's awaitItem() waits for the next state, so no sleep is needed. */
class ShopViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val cart = FakeCart()
    private val prices = PriceCalculator(Clock.systemUTC(), promos = emptyList())

    @Test
    fun `the catalog is loading first and then shows the products`() = runTest {
        val viewModel = ShopViewModel(FakeCatalog(), cart, prices, CheckoutUseCase(cart, FakeOrders()))

        viewModel.state.test {
            assertThat(awaitItem().catalog).isEqualTo(CatalogState.Loading)
            assertThat(awaitItem().catalog).isEqualTo(CatalogState.Loaded(listOf(TEA, HONEY)))
        }
    }
}
