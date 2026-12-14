import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseCentsTest {
    @Test fun `whole amounts and two decimals`() {
        assertEquals(1200L, parseCents("12"))
        assertEquals(1205L, parseCents("12.05"))
        assertEquals(7L, parseCents("0.07"))
    }

    @Test fun `one decimal means tens of cents`() {
        assertEquals("12.5 is twelve euros fifty", 1250L, parseCents("12.5"))
    }

    @Test fun `negative amounts`() {
        assertEquals(-50L, parseCents("-0.50"))
    }

    @Test fun `anything else is null`() {
        for (bad in listOf("", "abc", "12.", ".5", "12.345", "1,50", "--1", " 12")) {
            assertNull("'$bad' should be rejected", parseCents(bad))
        }
    }
}
