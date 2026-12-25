package com.shoptests.mobile

import io.appium.java_client.AppiumBy
import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.android.options.UiAutomator2Options
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.openqa.selenium.WebElement
import org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable
import org.openqa.selenium.support.ui.WebDriverWait
import java.io.File
import java.net.URI
import java.time.Duration

/** Drives the finished app from outside, like a user. The app runs in its fake mode, so it needs no server. */
@Tag("mobile")
class CheckoutTest {
    private val apk = File(System.getenv("APK") ?: "../pulsecart-android/app/build/outputs/apk/debug/app-debug.apk")

    private val driver = AndroidDriver(
        URI(System.getenv("APPIUM_URL") ?: "http://127.0.0.1:4723").toURL(),
        UiAutomator2Options()
            .setApp(apk.canonicalPath) // Appium installs it
            .setFullReset(false)
            .setAppWaitActivity("*"),
    )
    private val wait = WebDriverWait(driver, Duration.ofSeconds(20))

    /** PulseCart shows its Compose test tags as resource ids. They have no package name in front, so By.id does not find them. */
    private fun tag(name: String): WebElement =
        wait.until(elementToBeClickable(AppiumBy.androidUIAutomator("new UiSelector().resourceId(\"$name\")")))

    @AfterEach fun endSession() = driver.quit()

    // GIVEN
    @Test
    fun `a customer buys one product`() {
        tag("add_to_cart_TEA-1").click()
        tag("open_cart").click()
        tag("checkout_button").click()

        assertThat(tag("order_confirmed").text).isEqualTo("Order confirmed")
    }

    // YOUR TURN

    @Test @Disabled("your turn: the travel mug, MUG-1. The message has the tag checkout_error")
    fun `a sold-out product shows a message and no confirmation`() {}
}
