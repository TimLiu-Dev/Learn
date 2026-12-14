import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WithdrawTest {
    @Test fun `a withdrawal that fits succeeds`() {
        val b = AtomicLong(100)
        assertTrue(withdraw(b, 30))
        assertEquals(70L, b.get())
    }

    @Test fun `taking exactly everything is allowed`() {
        val b = AtomicLong(50)
        assertTrue(withdraw(b, 50))
        assertEquals(0L, b.get())
    }

    @Test fun `a withdrawal that does not fit returns false and changes nothing`() {
        val b = AtomicLong(20)
        assertFalse("there are only 20", withdraw(b, 21))
        assertEquals(20L, b.get())
    }

    @Test fun `two threads racing never overdraw`() {
        val b = AtomicLong(10_000)
        val ok = AtomicInteger()
        val threads = List(2) { Thread { repeat(1_000) { if (withdraw(b, 7)) ok.incrementAndGet() } } }
        threads.forEach { it.start() }; threads.forEach { it.join() }
        assertEquals("10000 / 7 = 1428 withdrawals fit", 1428, ok.get())
        assertEquals(4L, b.get())
    }
}
