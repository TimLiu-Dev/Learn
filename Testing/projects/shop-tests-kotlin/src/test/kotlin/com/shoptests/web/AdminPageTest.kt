package com.shoptests.web

import com.shoptests.support.User
import com.shoptests.support.baseUrl
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.openqa.selenium.By
import org.openqa.selenium.WebDriver
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeOptions
import org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated
import org.openqa.selenium.support.ui.WebDriverWait
import java.time.Duration

/** Page object: the only place that knows how the page is built. */
class AdminPage(private val driver: WebDriver) {
    // Selenium does not wait by itself, Playwright does. So every step that needs time waits for a visible result.
    private val wait = WebDriverWait(driver, Duration.ofSeconds(5))

    fun open() = apply { driver.get("$baseUrl/admin/index.html") }

    fun signIn(name: String, password: String) {
        wait.until(visibilityOfElementLocated(By.name("username"))).sendKeys(name)
        driver.findElement(By.name("password")).sendKeys(password)
        driver.findElement(By.cssSelector("#login button")).click()
    }

    fun ordersTitle(): String = wait.until(visibilityOfElementLocated(By.id("orders-title"))).text

    /** Waits until the page says something. */
    fun message(): String = wait.until { driver.findElement(By.id("message")).text.ifEmpty { null } }!!
}

@Tag("web")
class AdminPageTest {
    // Selenium finds or downloads the matching driver for your Chrome. HEADED=1 shows the window.
    private val driver = ChromeDriver(ChromeOptions().apply { if (System.getenv("HEADED") == null) addArguments("--headless=new") })
    private val page = AdminPage(driver)

    @AfterEach fun closeBrowser() = driver.quit()

    // GIVEN
    @Test
    fun `an admin signs in and sees the orders`() {
        page.open().signIn(User.admin.name, User.admin.password)

        assertThat(page.ordersTitle()).isEqualTo("Orders")
    }

    // YOUR TURN

    @Test @Disabled("your turn")
    fun `a wrong password shows a message`() {}

    @Test @Disabled("your turn: a customer signs in here. What should the page say?")
    fun `a customer is refused`() {}
}
