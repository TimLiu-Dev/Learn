package ex01

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Judges your fix. Look for both bugs yourself before you read this file: it gives them away. */
class PolicyJudgeTest {
    private val api = ReceiptApi()
    private fun send(method: String, path: String, token: String?, query: Map<String, String> = emptyMap()) =
        api.handle(Request(method, path, token, query))

    @Test
    fun `honest users can still work`() {
        assertEquals(200, send("GET", "/receipts/1001", "token-ana").status)
        val list = send("GET", "/receipts", "token-ana").body
        assertTrue("1001" in list && "1003" in list, "Ana must see both of her receipts, but got $list")
        assertEquals(204, send("DELETE", "/receipts/1001", "token-ana").status)
        assertEquals(404, send("GET", "/receipts/1001", "token-ana").status)
    }

    @Test
    fun `bug 1 is fixed`() {
        val foreign = send("GET", "/receipts/1002", "token-ana")
        assertFalse("dentist" in foreign.body, "Ana can still read Ben's receipt")
        assertEquals(send("GET", "/receipts/9999", "token-ana"), foreign, "foreign and missing receipts must look the same")
    }

    @Test
    fun `bug 2 is fixed`() {
        val reply = send("GET", "/receipts", "token-ana", mapOf("owner" to "ben"))
        assertFalse("dentist" in reply.body, "Ana can still get Ben's receipts in another way")
    }

    @Test
    fun `strangers cannot delete and visitors get nothing`() {
        assertEquals(404, send("DELETE", "/receipts/1001", "token-ben").status)
        assertEquals(200, send("GET", "/receipts/1001", "token-ana").status)
        assertEquals(401, send("GET", "/receipts/1001", null).status)
    }
}
