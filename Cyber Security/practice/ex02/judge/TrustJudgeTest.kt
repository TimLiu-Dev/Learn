package ex02

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrustJudgeTest {
    private val api = PaymentApi()

    private fun login(user: String): Response = api.handle(Request("POST", "/login", form = mapOf("user" to user, "password" to "$user-demo")))
    private fun cookies(user: String) = login(user).setCookies.associate { it.substringBefore("=") to it.substringAfter("=").substringBefore(";") }

    @Test
    fun `honest users can still work`() {
        val ana = cookies("ana")
        assertTrue("\"id\":7" in api.handle(Request("GET", "/debts", ana)).body)
        val paid = api.handle(Request("POST", "/payments", ana, mapOf("debtId" to "7", "amountCents" to "4500")))
        assertEquals(200, paid.status)
        assertTrue("\"settled\":true" in api.handle(Request("GET", "/debts", ana)).body)
        assertEquals(200, api.handle(Request("GET", "/support/debts", cookies("sam"))).status, "Sam works in support and needs this page")
    }

    @Test
    fun `a debt cannot be settled for less than it is`() {
        val ana = cookies("ana")
        for (amount in listOf("1", "0", "-4500")) {
            val reply = api.handle(Request("POST", "/payments", ana, mapOf("debtId" to "7", "amountCents" to amount)))
            val settled = "\"settled\":true" in api.handle(Request("GET", "/debts", ana)).body
            assertTrue(!settled || "\"chargedCents\":4500" in reply.body, "Ana settled 4500 cents by sending amountCents=$amount")
        }
    }

    @Test
    fun `nobody can choose their own role`() {
        assertEquals(403, api.handle(Request("GET", "/support/debts", cookies("ana") + ("role" to "support"))).status)
    }

    @Test
    fun `the session cookie is protected`() {
        val cookie = login("ana").setCookies.single { it.startsWith("session=") }.lowercase()
        for (flag in listOf("httponly", "secure", "samesite=")) assertTrue(flag in cookie, "$flag is missing in: $cookie")
        assertFalse("samesite=none" in cookie)
    }
}
