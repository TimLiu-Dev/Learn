package ex01

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class MyAccessTest {
    private val api = ReceiptApi()

    @Test
    fun `Ana reads her own receipt`() {
        assertEquals(200, api.handle(Request("GET", "/receipts/1001", "token-ana")).status)
    }

    @Test
    fun `a stranger cannot read a receipt`() {
        assertEquals(Response(404), api.handle(Request("GET", "/receipts/1001", "token-ben")))
    }

    @Test
    fun `a stranger cannot delete a receipt`() {
        assertEquals(404, api.handle(Request("DELETE", "/receipts/1001", "token-ben")).status)
        assertEquals(200, api.handle(Request("GET", "/receipts/1001", "token-ana")).status)
    }

    @Test
    fun `the owner parameter does not open other lists`() {
        val reply = api.handle(Request("GET", "/receipts", "token-ben", mapOf("owner" to "ana")))
        assertFalse("ana" in reply.body)
    }
}
