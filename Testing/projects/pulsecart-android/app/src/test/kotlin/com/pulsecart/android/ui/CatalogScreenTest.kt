package com.pulsecart.android.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.pulsecart.android.HONEY
import com.pulsecart.android.TEA
import com.pulsecart.domain.Product
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Worked example: draw one screen with plain values, act like a user, check what came out. */
@RunWith(AndroidJUnit4::class)
class CatalogScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `tapping add reports the product of that row`() {
        val added = mutableListOf<Product>()
        compose.setContent {
            PulseCartTheme {
                CatalogScreen(
                    catalog = CatalogState.Loaded(listOf(TEA, HONEY)),
                    itemCount = 0,
                    onAdd = { added += it },
                    onRetry = {},
                    onOpenCart = {},
                )
            }
        }

        compose.onNodeWithTag("add_to_cart_HONEY-1").performClick()

        compose.runOnIdle { assertThat(added).containsExactly(HONEY) }
    }
}
