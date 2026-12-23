package foundations

import kotlin.test.*

class BankTest {
    @Test fun `opposite transfers never deadlock`() {
        val a = Account(1, 100_000)
        val b = Account(2, 100_000)
        race(4, seconds = 5) { i -> repeat(20_000) { if (i % 2 == 0) transfer(a, b, 1) else transfer(b, a, 1) } }
        assertEquals(200_000, a.balance + b.balance)
    }

    @Test fun `refuses to overdraw`() {
        val a = Account(1, 10)
        val b = Account(2, 0)
        assertFalse(transfer(a, b, 11))
        assertTrue(transfer(a, b, 10))
        assertEquals(0 to 10L, a.balance.toInt() to b.balance)
    }
}
