package com.pulsecart.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulsecart.android.R
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.formatCents

/** Connects the ViewModel to the screens. The screens themselves take plain values, so tests can draw them alone. */
@Composable
fun ShopApp(viewModel: ShopViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // testTagsAsResourceId lets Maestro and UI Automator find a testTag as a resource id.
    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        Column(Modifier.safeDrawingPadding()) {
            when (state.screen) {
                Screen.CATALOG -> CatalogScreen(
                    catalog = state.catalog,
                    itemCount = state.itemCount,
                    onAdd = viewModel::add,
                    onRetry = viewModel::loadCatalog,
                    onOpenCart = { viewModel.show(Screen.CART) },
                )
                Screen.CART -> {
                    BackHandler { viewModel.show(Screen.CATALOG) }
                    CartScreen(
                        state = state,
                        onQuantity = viewModel::setQuantity,
                        onApplyPromo = viewModel::applyPromo,
                        onCheckout = viewModel::placeOrder,
                        onBack = { viewModel.show(Screen.CATALOG) },
                    )
                }
                Screen.CONFIRMED -> state.placed?.let { placed ->
                    BackHandler { viewModel.show(Screen.CATALOG) }
                    ConfirmationScreen(placed, onContinue = { viewModel.show(Screen.CATALOG) })
                }
            }
        }
    }
}

@Composable
fun ConfirmationScreen(placed: OrderResult.Placed, onContinue: () -> Unit) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.order_confirmed),
            Modifier.testTag("order_confirmed").semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.order_number, placed.orderId), Modifier.testTag("order_id"))
        Text(stringResource(R.string.total, formatCents(placed.totalCents)), Modifier.testTag("order_total"))
        Button(onContinue, Modifier.testTag("continue_shopping")) {
            Text(stringResource(R.string.continue_shopping))
        }
    }
}
