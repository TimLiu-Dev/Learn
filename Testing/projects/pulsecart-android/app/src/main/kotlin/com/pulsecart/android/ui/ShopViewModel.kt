package com.pulsecart.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CartRepository
import com.pulsecart.domain.CatalogSource
import com.pulsecart.domain.CheckoutUseCase
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.Price
import com.pulsecart.domain.PriceCalculator
import com.pulsecart.domain.Product
import com.pulsecart.domain.PromoStatus
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { CATALOG, CART, CONFIRMED }

sealed interface CatalogState {
    data object Loading : CatalogState
    data object Failed : CatalogState
    data class Loaded(val products: List<Product>) : CatalogState
}

/** Everything the screens show. The screens only draw this and report taps. */
data class ShopUiState(
    val screen: Screen = Screen.CATALOG,
    val catalog: CatalogState = CatalogState.Loading,
    val lines: List<CartLine> = emptyList(),
    val promoCode: String = "",
    val price: Price = Price(),
    val isPlacingOrder: Boolean = false,
    val failure: OrderResult.Failure? = null,
    val placed: OrderResult.Placed? = null,
) {
    val itemCount: Int get() = lines.sumOf { it.quantity }
}

class ShopViewModel(
    private val catalog: CatalogSource,
    private val cart: CartRepository,
    private val prices: PriceCalculator,
    private val checkout: CheckoutUseCase,
) : ViewModel() {
    private val ui = MutableStateFlow(ShopUiState())

    /** The cart comes from the database, so the screen always shows what is really stored. */
    val state: StateFlow<ShopUiState> = combine(ui, cart.lines()) { ui, lines ->
        ui.copy(lines = lines, price = prices.price(lines, ui.promoCode))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShopUiState())

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        ui.update { it.copy(catalog = CatalogState.Loading) }
        viewModelScope.launch {
            val loaded = try {
                CatalogState.Loaded(catalog.products())
            } catch (_: IOException) {
                CatalogState.Failed
            }
            ui.update { it.copy(catalog = loaded) }
        }
    }

    fun show(screen: Screen) = ui.update { it.copy(screen = screen, failure = null) }

    fun add(product: Product) {
        viewModelScope.launch { cart.add(product) }
    }

    fun setQuantity(sku: String, quantity: Int) {
        viewModelScope.launch { cart.setQuantity(sku, quantity) }
    }

    fun applyPromo(code: String) = ui.update { it.copy(promoCode = code.trim()) }

    fun placeOrder() {
        if (ui.value.isPlacingOrder) return // a second tap must not send a second order
        ui.update { it.copy(isPlacingOrder = true, failure = null) }
        viewModelScope.launch {
            // A code that gives no discount is not sent, so the server does not refuse the order because of it.
            val code = ui.value.promoCode
            val isApplied = prices.price(cart.lines().first(), code).promoStatus == PromoStatus.Applied
            when (val result = checkout(code.takeIf { isApplied })) {
                is OrderResult.Placed -> ui.update {
                    it.copy(isPlacingOrder = false, screen = Screen.CONFIRMED, placed = result, promoCode = "")
                }
                is OrderResult.Failure -> ui.update { it.copy(isPlacingOrder = false, failure = result) }
            }
        }
    }
}
