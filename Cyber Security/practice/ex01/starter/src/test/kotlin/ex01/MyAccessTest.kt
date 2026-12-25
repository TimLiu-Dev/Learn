package ex01

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Your tests. JUnit creates a new ReceiptApi for each test, so tests do not disturb each other. */
class MyAccessTest {
    private val api = ReceiptApi()

    @Test
    fun `Ana reads her own receipt`() {
        assertEquals(200, api.handle(Request("GET", "/receipts/1001", "token-ana")).status)
    }

    // TODO: a stranger cannot read a receipt
    // TODO: a stranger cannot delete a receipt, and it is still there afterwards
    // TODO: a test for the second bug
}
