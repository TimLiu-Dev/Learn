package com.pulsecart.android.ui

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.pulsecart.android.HONEY
import com.pulsecart.android.TEA
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Worked example: a screenshot test. The picture in src/test/screenshots is the expected look.
 * recordRoborazziDebug writes it, verifyRoborazziDebug compares with it, and a plain test run does neither.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class CatalogScreenshotTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun catalogLight() {
        compose.setContent {
            PulseCartTheme(darkTheme = false) {
                Surface {
                    CatalogScreen(CatalogState.Loaded(listOf(TEA, HONEY)), itemCount = 2, onAdd = {}, onRetry = {}, onOpenCart = {})
                }
            }
        }

        compose.onRoot().captureRoboImage("src/test/screenshots/catalog_light.png")
    }
}
