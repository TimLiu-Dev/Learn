package ex02

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MyTrustTest {
    @Test
    fun `without a session nothing works`() {
        assertEquals(401, PaymentApi().handle(Request("GET", "/debts")).status)
    }

}
