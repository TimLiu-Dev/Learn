package com.pulsecart.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pulsecart.android.R
import com.pulsecart.domain.Product
import com.pulsecart.domain.formatCents

@Composable
fun CatalogScreen(
    catalog: CatalogState,
    itemCount: Int,
    onAdd: (Product) -> Unit,
    onRetry: () -> Unit,
    onOpenCart: () -> Unit,
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.app_name),
                Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            Button(onOpenCart, Modifier.testTag("open_cart")) { Text(stringResource(R.string.open_cart, itemCount)) }
        }
        when (catalog) {
            CatalogState.Loading -> {
                val loading = stringResource(R.string.loading)
                CircularProgressIndicator(Modifier.testTag("catalog_loading").semantics { contentDescription = loading })
            }
            CatalogState.Failed -> {
                Text(stringResource(R.string.catalog_failed), Modifier.testTag("catalog_error"))
                Button(onRetry, Modifier.testTag("retry_catalog")) { Text(stringResource(R.string.retry)) }
            }
            is CatalogState.Loaded -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(catalog.products, key = { it.sku }) { ProductRow(it, onAdd) }
            }
        }
    }
}

@Composable
private fun ProductRow(product: Product, onAdd: (Product) -> Unit) {
    Row(
        Modifier.fillMaxWidth().testTag("catalog_item_${product.sku}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(product.name, color = Color(0xFF191C1B), style = MaterialTheme.typography.titleMedium)
            Text(formatCents(product.priceCents))
        }
        // Every button shows "Add". A screen reader user hears which product it adds.
        val label = stringResource(R.string.add_to_cart_label, product.name)
        OutlinedButton(
            onClick = { onAdd(product) },
            Modifier.testTag("add_to_cart_${product.sku}").semantics { contentDescription = label },
        ) { Text(stringResource(R.string.add)) }
    }
}
