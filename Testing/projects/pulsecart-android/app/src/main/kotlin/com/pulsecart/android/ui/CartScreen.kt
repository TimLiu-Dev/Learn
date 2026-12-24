package com.pulsecart.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pulsecart.android.R
import com.pulsecart.domain.CartLine
import com.pulsecart.domain.OrderResult
import com.pulsecart.domain.PromoStatus
import com.pulsecart.domain.formatCents

@Composable
fun CartScreen(
    state: ShopUiState,
    onQuantity: (sku: String, quantity: Int) -> Unit,
    onApplyPromo: (String) -> Unit,
    onCheckout: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onBack, Modifier.testTag("back_to_catalog")) { Text(stringResource(R.string.back_to_catalog)) }
        Text(
            stringResource(R.string.cart_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (state.lines.isEmpty()) Text(stringResource(R.string.cart_empty), Modifier.testTag("cart_empty"))
        state.lines.forEach { CartLineRow(it, onQuantity) }

        PromoField(state.promoCode, state.price.promoStatus, onApplyPromo)
        if (state.price.discountCents > 0) {
            Text(stringResource(R.string.discount, formatCents(state.price.discountCents)), Modifier.testTag("cart_discount"))
        }
        Text(
            stringResource(R.string.total, formatCents(state.price.totalCents)),
            Modifier.testTag("cart_total"),
            style = MaterialTheme.typography.titleLarge,
        )
        state.failure?.let {
            // liveRegion: a screen reader reads the message aloud when it appears.
            Text(
                failureText(it),
                Modifier.testTag("checkout_error").semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onCheckout,
            Modifier.fillMaxWidth().testTag("checkout_button"),
            enabled = state.lines.isNotEmpty() && !state.isPlacingOrder,
        ) { Text(stringResource(if (state.isPlacingOrder) R.string.placing_order else R.string.place_order)) }
    }
}

@Composable
private fun CartLineRow(line: CartLine, onQuantity: (String, Int) -> Unit) {
    val sku = line.product.sku
    val fewer = stringResource(R.string.remove_one, line.product.name)
    val more = stringResource(R.string.add_one, line.product.name)
    Row(Modifier.fillMaxWidth().testTag("cart_line_$sku"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(line.product.name, style = MaterialTheme.typography.titleMedium)
            Text(formatCents(line.totalCents))
        }
        TextButton(
            { onQuantity(sku, line.quantity - 1) },
            Modifier.testTag("decrease_$sku").semantics { contentDescription = fewer },
        ) { Text("−") }
        Text("${line.quantity}", Modifier.testTag("quantity_$sku"))
        TextButton(
            { onQuantity(sku, line.quantity + 1) },
            Modifier.testTag("increase_$sku").semantics { contentDescription = more },
        ) { Text("+") }
    }
}

@Composable
private fun PromoField(appliedCode: String, status: PromoStatus, onApply: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf(appliedCode) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.weight(1f).testTag("promo_field"),
            label = { Text(stringResource(R.string.promo_code)) },
            singleLine = true,
        )
        TextButton({ onApply(code) }, Modifier.testTag("apply_promo")) { Text(stringResource(R.string.apply)) }
    }
    val message = when (status) {
        PromoStatus.None -> return
        PromoStatus.Applied -> stringResource(R.string.promo_applied)
        PromoStatus.Unknown -> stringResource(R.string.promo_unknown)
        PromoStatus.NotActive -> stringResource(R.string.promo_not_active)
        is PromoStatus.BelowMinimum -> stringResource(R.string.promo_below_minimum, formatCents(status.minimumCents))
    }
    Text(message, Modifier.testTag("promo_message").semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun failureText(failure: OrderResult.Failure): String = when (failure) {
    OrderResult.EmptyCart -> stringResource(R.string.cart_empty)
    OrderResult.OutOfStock -> stringResource(R.string.out_of_stock)
    OrderResult.PaymentDeclined -> stringResource(R.string.payment_declined)
    is OrderResult.Invalid -> stringResource(R.string.order_invalid, failure.detail)
    is OrderResult.RateLimited -> stringResource(R.string.rate_limited, failure.retryAfterSeconds)
    OrderResult.SignedOut -> stringResource(R.string.signed_out)
    OrderResult.Unavailable -> stringResource(R.string.unavailable)
}
