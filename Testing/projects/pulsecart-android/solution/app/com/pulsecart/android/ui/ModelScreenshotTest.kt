package com.pulsecart.android.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.pulsecart.android.HONEY
import com.pulsecart.android.TEA
import com.pulsecart.domain.CartLine
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Price
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ModelScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun check(name: String, dark: Boolean = false, screen: @Composable () -> Unit) {
        compose.setContent { PulseCartTheme(darkTheme = dark) { Surface { screen() } } }
        compose.onRoot().captureRoboImage("../solution/screenshots/$name.png")
    }

    private val catalog = @Composable {
        CatalogScreen(CatalogState.Loaded(listOf(TEA, HONEY)), itemCount = 2, onAdd = {}, onRetry = {}, onOpenCart = {})
    }

    private val cart = @Composable {
        val lines = listOf(CartLine(TEA, 2), CartLine(HONEY, 1))
        val state = ShopUiState(lines = lines, price = Price(1_799), failure = OrderResult.OutOfStock)
        CartScreen(state, onQuantity = { _, _ -> }, onApplyPromo = {}, onCheckout = {}, onBack = {})
    }

    @Test
    fun catalogDark() = check("catalog_dark", dark = true) { catalog() }

    @Test
    fun cartWithError() = check("cart_error") { cart() }

    @Test
    fun cartLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        check("cart_font_200") { cart() }
    }

    @Test
    @Config(qualifiers = "+ar-ldrtl") // Arabic is written right to left; the texts stay English without a translation
    fun catalogRightToLeft() = check("catalog_rtl") { catalog() }
}
