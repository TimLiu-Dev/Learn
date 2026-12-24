package com.pulsecart.android

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on an emulator in fake mode: ./gradlew :app:connectedDebugAndroidTest -Psolution */
@RunWith(AndroidJUnit4::class)
class ModelDeviceTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    // testTagsAsResourceId makes the plain tag the resource id, without "com.pulsecart.android:id/".
    private fun find(tag: String) = checkNotNull(device.wait(Until.findObject(By.res(tag)), 10_000)) { "no $tag on screen" }

    @Test
    fun buyOneTea() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))

        find("add_to_cart_TEA-1").click()
        find("open_cart").click()
        find("checkout_button").click()

        assertThat(find("order_confirmed").text).isEqualTo("Order confirmed")
    }
}
