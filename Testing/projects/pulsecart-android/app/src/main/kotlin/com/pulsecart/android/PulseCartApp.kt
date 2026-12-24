package com.pulsecart.android

import android.app.Application
import com.pulsecart.android.data.CartDatabase
import com.pulsecart.android.data.FakeShop
import com.pulsecart.android.data.HttpShop
import com.pulsecart.android.data.RoomCartRepository
import com.pulsecart.android.data.TokenStore
import com.pulsecart.android.data.createPulseOrderApi
import com.pulsecart.android.ui.ShopViewModel
import com.pulsecart.domain.CheckoutUseCase
import com.pulsecart.domain.PriceCalculator
import com.pulsecart.domain.Promo
import java.time.Clock
import java.time.Instant

class PulseCartApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Dependency injection by hand: one place that builds the real objects. Tests build their own. */
class AppContainer(app: Application) {
    private val prices = PriceCalculator(Clock.systemUTC(), PROMOS)
    private val cart = RoomCartRepository(CartDatabase.open(app).cartDao())
    private val fakeShop = FakeShop(prices)
    private val httpShop by lazy {
        val tokens = TokenStore(BuildConfig.ACCESS_TOKEN, BuildConfig.REFRESH_TOKEN)
        HttpShop(createPulseOrderApi(BuildConfig.BASE_URL, tokens))
    }
    private val isLive = BuildConfig.MODE == "live"

    fun shopViewModel() = ShopViewModel(
        catalog = if (isLive) httpShop else fakeShop,
        cart = cart,
        prices = prices,
        checkout = CheckoutUseCase(cart, if (isLive) httpShop else fakeShop),
    )

    private companion object {
        val PROMOS = listOf(
            Promo(
                code = "SAVE10",
                percentOff = 10,
                minimumCents = 2_000,
                startsAt = Instant.parse("2026-01-01T00:00:00Z"),
                endsAt = Instant.parse("2030-01-01T00:00:00Z"),
            ),
        )
    }
}
