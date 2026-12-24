package com.pulsecart.android.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.pulsecart.android.FakeCart
import com.pulsecart.android.FakeCatalog
import com.pulsecart.android.FakeOrders
import com.pulsecart.android.HONEY
import com.pulsecart.android.TEA
import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CheckoutUseCase
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Price
import com.pulsecart.domain.PriceCalculator
import java.time.Clock
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelScreensTest {
    @get:Rule val compose = createComposeRule()

    private fun showCatalog(catalog: CatalogState, onRetry: () -> Unit = {}) = compose.setContent {
        PulseCartTheme { CatalogScreen(catalog, itemCount = 0, onAdd = {}, onRetry = onRetry, onOpenCart = {}) }
    }

    private fun showCart(
        state: ShopUiState,
        onQuantity: (String, Int) -> Unit = { _, _ -> },
        onApplyPromo: (String) -> Unit = {},
    ) = compose.setContent {
        PulseCartTheme { CartScreen(state, onQuantity, onApplyPromo, onCheckout = {}, onBack = {}) }
    }

    @Test
    fun `a screen reader hears which product a button adds`() {
        showCatalog(CatalogState.Loaded(listOf(TEA, HONEY)))
        compose.onNodeWithContentDescription("Add Green tea to cart").assertIsDisplayed()
        compose.onNodeWithContentDescription("Add Wild honey to cart").assertIsDisplayed()
    }

    @Test
    fun `a failed catalog offers a retry`() {
        var retries = 0
        showCatalog(CatalogState.Failed, onRetry = { retries++ })
        compose.onNodeWithText("Try again").performClick()
        compose.runOnIdle { assertThat(retries).isEqualTo(1) }
    }

    @Test
    fun `an empty cart cannot be ordered`() {
        showCart(ShopUiState())
        compose.onNodeWithText("Your cart is empty.").assertIsDisplayed()
        compose.onNodeWithTag("checkout_button").assertIsNotEnabled()
    }

    @Test
    fun `the buttons of a line ask for one more or one less and are big enough`() {
        val asked = mutableListOf<Pair<String, Int>>()
        showCart(ShopUiState(lines = listOf(CartLine(TEA, 2))), onQuantity = { sku, n -> asked += sku to n })
        listOf("Add one Green tea", "Remove one Green tea").forEach {
            val button = compose.onNodeWithContentDescription(it)
            val touchArea = button.fetchSemanticsNode().touchBoundsInRoot // can be larger than the drawn button
            with(compose.density) {
                assertThat(touchArea.width.toDp().value).isAtLeast(48f)
                assertThat(touchArea.height.toDp().value).isAtLeast(48f)
            }
            button.performClick()
        }
        compose.runOnIdle { assertThat(asked).containsExactly("TEA-1" to 3, "TEA-1" to 1).inOrder() }
    }

    @Test
    fun `the typed code is applied and the discount is shown`() {
        var applied = ""
        showCart(ShopUiState(price = Price(3_000, 300)), onApplyPromo = { applied = it })
        compose.onNodeWithTag("promo_field").performTextInput("SAVE10")
        compose.onNodeWithText("Apply").performClick()
        compose.runOnIdle { assertThat(applied).isEqualTo("SAVE10") }
        compose.onNodeWithTag("cart_discount").assertTextEquals("Discount: -$3.00")
        compose.onNodeWithTag("cart_total").assertTextEquals("Total: $27.00")
    }

    @Test
    fun `a rate limit says how long to wait and the button stays enabled`() {
        showCart(ShopUiState(lines = listOf(CartLine(TEA, 1)), failure = OrderResult.RateLimited(7)))
        compose.onNodeWithText("Too many requests. Try again in 7 seconds.").assertIsDisplayed()
        compose.onNodeWithTag("checkout_button").assertIsEnabled()
    }

    @Test
    fun `a user can go from the catalog to a confirmed order`() {
        val cart = FakeCart()
        val orders = FakeOrders(OrderResult.Placed("o-9", 450))
        val prices = PriceCalculator(Clock.systemUTC(), emptyList())
        val viewModel = ShopViewModel(FakeCatalog(), cart, prices, CheckoutUseCase(cart, orders))
        compose.setContent { PulseCartTheme { ShopApp(viewModel) } }

        compose.onNodeWithTag("add_to_cart_TEA-1").performClick()
        compose.onNodeWithTag("open_cart").assertTextEquals("Cart (1)").performClick()
        compose.onNodeWithTag("checkout_button").performClick()

        compose.onNodeWithText("Order confirmed").assertIsDisplayed()
        compose.onNodeWithText("Order number: o-9").assertIsDisplayed()
    }
}
