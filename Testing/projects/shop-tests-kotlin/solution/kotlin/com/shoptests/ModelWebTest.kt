package com.shoptests

import com.shoptests.support.User
import com.shoptests.web.AdminPage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeOptions

@Tag("web")
class ModelWebTest {
    private val driver = ChromeDriver(ChromeOptions().addArguments("--headless=new"))
    private val page = AdminPage(driver)

    @AfterEach fun closeBrowser() = driver.quit()

    @Test
    fun `a wrong password shows a message`() {
        page.open().signIn("admin", "wrong")
        assertThat(page.message()).isEqualTo("Wrong user name or password.")
    }

    @Test
    fun `a customer is refused`() {
        page.open().signIn(User.ana.name, User.ana.password)
        assertThat(page.message()).isEqualTo("This account is not an admin.")
    }
}
