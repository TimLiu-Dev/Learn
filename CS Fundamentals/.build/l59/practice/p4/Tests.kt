import org.junit.Assert.assertEquals
import org.junit.Test

class BurnRateTest {
    private val slo = 0.999
    private fun quiet() = mutableMapOf(
        "5m" to Window(5_000, 0), "30m" to Window(30_000, 3), "1h" to Window(60_000, 6),
        "6h" to Window(360_000, 36), "3d" to Window(4_320_000, 432))

    @Test fun `errors at exactly the budget burn at rate 1`() {
        assertEquals(1.0, burnRate(Window(100_000, 100), slo), 1e-9)
        assertEquals("30 errors in 10,000", 3.0, burnRate(Window(10_000, 30), slo), 1e-9)
    }

    @Test fun `a window with no requests burns nothing`() {
        assertEquals(0.0, burnRate(Window(0, 0), slo), 0.0)
    }

    @Test fun `the workbook's numbers for budget spent`() {
        assertEquals("14.4 for 1 hour", 0.02, budgetSpent(14.4, 1.0), 1e-9)
        assertEquals("36 for 1 hour", 0.05, budgetSpent(36.0, 1.0), 1e-9)
        assertEquals("6 for 6 hours", 0.05, budgetSpent(6.0, 6.0), 1e-9)
    }

    @Test fun `a sharp outage pages`() {
        val w = quiet().apply { put("1h", Window(60_000, 1_200)); put("5m", Window(5_000, 1_000)) }
        assertEquals(Action.PAGE, decide(w, slo))
    }

    @Test fun `after the fix the page stops though the hour still looks bad`() {
        val w = quiet().apply { put("1h", Window(60_000, 1_200)); put("5m", Window(5_000, 1)) }
        assertEquals(Action.NONE, decide(w, slo))
    }

    @Test fun `a slow leak pages through the 6 hour rule and a slow burn opens a ticket`() {
        val leak = quiet().apply { put("6h", Window(360_000, 2_880)); put("30m", Window(30_000, 240)) }
        assertEquals("burning 8x for hours", Action.PAGE, decide(leak, slo))
        val slow = quiet().apply { put("3d", Window(4_320_000, 6_480)); put("6h", Window(360_000, 540)) }
        assertEquals("burning 1.5x for days", Action.TICKET, decide(slow, slo))
        assertEquals("normal traffic", Action.NONE, decide(quiet(), slo))
    }
}
