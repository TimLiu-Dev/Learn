package backend

import foundations.race
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class PaymentsTest {
    @Test fun `twenty simultaneous retries charge once`() {
        val charges = AtomicInteger()
        val payments = Payments { Thread.sleep(50); "receipt-${charges.incrementAndGet()}" }
        val got = ConcurrentLinkedQueue<String>()
        race(20) { got += payments.pay("k", 10) }
        assertEquals(1, charges.get())
        assertEquals(List(20) { "receipt-1" }, got.toList())
    }

    @Test fun `different keys are different payments`() {
        val charges = AtomicInteger()
        val payments = Payments { "receipt-${charges.incrementAndGet()}" }
        race(10) { payments.pay("k$it", 10) }
        assertEquals(10, charges.get())
    }

    @Test fun `a key cannot be reused for another amount`() {
        val payments = Payments { "ok" }
        payments.pay("k", 10)
        assertFailsWith<KeyReusedException> { payments.pay("k", 99) }
    }

    @Test fun `a failed charge can be retried`() {
        var attempts = 0
        val payments = Payments { if (++attempts == 1) error("declined") else "ok" }
        assertEquals("declined", assertFailsWith<IllegalStateException> { payments.pay("k", 10) }.message)
        assertEquals("ok", payments.pay("k", 10))
    }
}
